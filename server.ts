import 'dotenv/config';
import { GoogleGenAI, ThinkingLevel, Type } from '@google/genai';
import express from 'express';
import fs from 'fs';
import JSZip from 'jszip';
import multer from 'multer';
import path from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT) || 3000;
const GEMINI_MODEL = 'gemini-4-hydrogen';

let cachedGeminiClient: GoogleGenAI | null = null;

function createGeminiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error(
      'GEMINI_API_KEY is not configured. Please check Settings > Secrets.'
    );
  }
  if (!cachedGeminiClient) {
    cachedGeminiClient = new GoogleGenAI({
      apiKey,
      httpOptions: {
        headers: {
          'User-Agent': 'aistudio-build',
        },
      },
    });
  }
  return cachedGeminiClient;
}

function decodeXmlEntities(text: string): string {
  return text
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&apos;/g, "'")
    .replace(/&#(\d+);/g, (_, num) => String.fromCharCode(Number(num)))
    .replace(/&#x([0-9a-fA-F]+);/g, (_, hex) =>
      String.fromCharCode(parseInt(hex, 16))
    );
}

async function extractPptxText(buffer: Buffer): Promise<string> {
  const zip = await JSZip.loadAsync(buffer);
  const slideEntries = Object.keys(zip.files)
    .filter((name) => /^ppt\/slides\/slide\d+\.xml$/i.test(name))
    .sort((a, b) => {
      const numA = Number(a.match(/slide(\d+)\.xml$/i)?.[1] ?? 0);
      const numB = Number(b.match(/slide(\d+)\.xml$/i)?.[1] ?? 0);
      return numA - numB;
    });

  if (slideEntries.length === 0) {
    throw new Error(
      'No slides were found inside this PPTX file. Please verify the file is a valid PowerPoint presentation.'
    );
  }

  const sections = await Promise.all(
    slideEntries.map(async (slidePath, i) => {
      const xml = await zip.files[slidePath].async('string');
      const textRegex = /<a:t[^>]*>([\s\S]*?)<\/a:t>/g;
      const runs: string[] = [];
      let match: RegExpExecArray | null = textRegex.exec(xml);
      while (match !== null) {
        const cleaned = decodeXmlEntities(match[1]).trim();
        if (cleaned) runs.push(cleaned);
        match = textRegex.exec(xml);
      }

      const slideNum = i + 1;
      const notesPath = `ppt/notesSlides/notesSlide${slideNum}.xml`;
      let notesText = '';
      if (zip.files[notesPath]) {
        const notesXml = await zip.files[notesPath].async('string');
        const noteRegex = /<a:t[^>]*>([\s\S]*?)<\/a:t>/g;
        const noteRuns: string[] = [];
        let nMatch: RegExpExecArray | null = noteRegex.exec(notesXml);
        while (nMatch !== null) {
          const cleaned = decodeXmlEntities(nMatch[1]).trim();
          if (cleaned) noteRuns.push(cleaned);
          nMatch = noteRegex.exec(notesXml);
        }
        notesText = noteRuns.join(' ').trim();
      }

      const body = runs.join(' ').replace(/\s+/g, ' ').trim();
      if (!body && !notesText) return '';
      return `--- Slide ${slideNum} ---\n${body}${notesText ? `\nSpeaker Notes: ${notesText}` : ''}`;
    })
  );

  return sections.filter(Boolean).join('\n\n').slice(0, 60000);
}

function extractLegacyPptText(buffer: Buffer): string {
  // Best-effort extraction of UTF-16LE and ASCII text chunks from legacy binary .ppt decks
  const utf16Text = buffer.toString('utf16le');
  const utf16Matches =
    utf16Text.match(/[A-Za-z0-9][A-Za-z0-9 ,.;:()\-–—'"?!%+/]{12,}/g) ?? [];

  const latinText = buffer.toString('latin1');
  const asciiMatches =
    latinText.match(/[A-Za-z0-9][A-Za-z0-9 ,.;:()\-–—'"?!%+/]{18,}/g) ?? [];

  const combined = Array.from(new Set([...utf16Matches, ...asciiMatches]))
    .filter(
      (line) =>
        !/Microsoft|PowerPoint|Arial|Calibri|Times New Roman|Slide Master|Click to edit/i.test(
          line
        )
    )
    .join('\n')
    .slice(0, 50000);

  return combined.trim();
}

interface RawQuestion {
  type?: string;
  prompt?: string;
  options?: string[];
  correctAnswer?: string;
  explanation?: string;
}

function sanitizeQuestion(
  raw: RawQuestion,
  index: number,
  fallbackType: 'mcq' | 'true_false' | 'short_answer'
) {
  const allowedTypes = new Set(['mcq', 'true_false', 'short_answer']);
  const type = (
    raw.type && allowedTypes.has(raw.type) ? raw.type : fallbackType
  ) as 'mcq' | 'true_false' | 'short_answer';

  const prompt = String(raw.prompt ?? '')
    .trim()
    .slice(0, 500);
  const explanation = String(
    raw.explanation ?? 'Review the lecture material for the underlying concept.'
  )
    .trim()
    .slice(0, 600);

  if (type === 'true_false') {
    const normalized = String(raw.correctAnswer ?? '')
      .trim()
      .toLowerCase();
    const correctAnswer = normalized.startsWith('f') ? 'False' : 'True';
    return {
      id: `q_${Date.now()}_${index + 1}`,
      type,
      prompt: prompt || `Statement ${index + 1}`,
      options: ['True', 'False'],
      correctAnswer,
      explanation,
    };
  }

  if (type === 'short_answer') {
    const correctAnswer = String(raw.correctAnswer ?? '')
      .trim()
      .slice(0, 300);
    return {
      id: `q_${Date.now()}_${index + 1}`,
      type,
      prompt: prompt || `Short answer question ${index + 1}`,
      options: [] as string[],
      correctAnswer: correctAnswer || 'Key concept from the lecture.',
      explanation,
    };
  }

  // MCQ
  let options = Array.isArray(raw.options)
    ? raw.options
        .map((o) => String(o ?? '').trim().slice(0, 220))
        .filter(Boolean)
        .slice(0, 6)
    : [];

  let correctAnswer = String(raw.correctAnswer ?? '')
    .trim()
    .slice(0, 220);

  if (options.length < 2) {
    options = [
      correctAnswer || 'Option A',
      'Option B',
      'Option C',
      'Option D',
    ];
  }

  if (!correctAnswer || !options.includes(correctAnswer)) {
    const ciMatch = options.find(
      (opt) => opt.toLowerCase() === correctAnswer.toLowerCase()
    );
    correctAnswer = ciMatch ?? options[0];
  }

  return {
    id: `q_${Date.now()}_${index + 1}`,
    type: 'mcq' as const,
    prompt: prompt || `Question ${index + 1}`,
    options,
    correctAnswer,
    explanation,
  };
}

function formatGeminiError(err: unknown): { status: number; message: string } {
  const raw = err instanceof Error ? err.message : String(err);
  if (raw.includes('API_KEY_INVALID') || raw.includes('PERMISSION_DENIED') || raw.includes('403')) {
    return {
      status: 403,
      message:
        'Gemini API key error. Please check your API key in Settings > Secrets.',
    };
  }
  if (raw.includes('RESOURCE_EXHAUSTED') || raw.includes('429')) {
    return {
      status: 429,
      message:
        'Gemini rate limit reached. Please wait a moment and try again.',
    };
  }
  return {
    status: 500,
    message: raw || 'An unexpected AI generation error occurred.',
  };
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '5mb' }));

  const upload = multer({
    storage: multer.memoryStorage(),
    limits: { fileSize: 25 * 1024 * 1024 }, // 25 MB max
  });

  app.get('/api/health', (_req, res) => {
    res.json({ ok: true });
  });

  // 1. Generate quiz from uploaded PDF / PPT / PPTX or pasted lecture notes
  app.post('/api/quiz/generate', upload.single('file'), async (req, res) => {
    try {
      const countRaw = Number(req.body.questionCount ?? 10);
      const questionCount = Math.max(5, Math.min(30, Number.isFinite(countRaw) ? Math.round(countRaw) : 10));

      const difficultyRaw = String(req.body.difficulty ?? 'medium').toLowerCase();
      const difficulty = (
        ['easy', 'medium', 'hard'].includes(difficultyRaw)
          ? difficultyRaw
          : 'medium'
      ) as 'easy' | 'medium' | 'hard';

      const questionTypeRaw = String(req.body.questionType ?? 'mcq').toLowerCase();
      const questionType = (
        ['mcq', 'true_false', 'short_answer', 'mixed'].includes(questionTypeRaw)
          ? questionTypeRaw
          : 'mcq'
      ) as 'mcq' | 'true_false' | 'short_answer' | 'mixed';

      const notesText = String(req.body.notesText ?? '').trim();
      const file = req.file;

      if (!file && notesText.length < 30) {
        res.status(400).json({
          error:
            'Please upload a PDF/PPT/PPTX lecture file or paste at least 30 characters of lecture notes.',
        });
        return;
      }

      const typeInstruction =
        questionType === 'mcq'
          ? 'Every question MUST be type "mcq" with exactly 4 distinct options, and "correctAnswer" MUST match one of those options verbatim.'
          : questionType === 'true_false'
            ? 'Every question MUST be type "true_false" with options ["True", "False"] and "correctAnswer" set to either "True" or "False".'
            : questionType === 'short_answer'
              ? 'Every question MUST be type "short_answer" with an empty options array [] and a concise, accurate model answer in "correctAnswer".'
              : 'Create a balanced mix of "mcq" (4 options), "true_false" (options ["True", "False"]), and "short_answer" (options []) questions.';

      const promptInstructions = `You are an expert university instructor and assessment designer.
Analyze the provided lecture material and generate a high-quality quiz of EXACTLY ${questionCount} questions.
Difficulty level: ${difficulty.toUpperCase()}.
Question type rule: ${typeInstruction}

Requirements:
- Base every question strictly on concepts, definitions, processes, or insights in the lecture material.
- Test genuine comprehension and application (avoid trivial slide-number questions).
- For each question, write a crisp 1-sentence "explanation" explaining why the correct answer is right.
- Provide a concise quiz "title" (max 90 chars), a 1-sentence "description" (max 220 chars), and a compact "sourceSummary" (450–900 chars summarizing key lecture facts so individual questions can be regenerated later).`;

      const parts: Array<
        | { text: string }
        | { inlineData: { mimeType: string; data: string } }
      > = [];

      if (file) {
        const ext = path.extname(file.originalname || '').toLowerCase();
        const isPdf =
          ext === '.pdf' || file.mimetype === 'application/pdf';
        const isPptx =
          ext === '.pptx' ||
          file.mimetype ===
            'application/vnd.openxmlformats-officedocument.presentationml.presentation';
        const isPpt =
          ext === '.ppt' ||
          file.mimetype === 'application/vnd.ms-powerpoint';

        if (isPdf) {
          parts.push({
            inlineData: {
              mimeType: 'application/pdf',
              data: file.buffer.toString('base64'),
            },
          });
          if (notesText) {
            parts.push({
              text: `Additional Teacher Notes:\n${notesText.slice(0, 15000)}`,
            });
          }
          parts.push({ text: promptInstructions });
        } else if (isPptx) {
          const slideText = await extractPptxText(file.buffer);
          if (slideText.length < 30) {
            res.status(400).json({
              error:
                'This PPTX appears to contain mostly images with very little selectable text. Please export it as a PDF or paste lecture notes instead.',
            });
            return;
          }
          parts.push({
            text: `Lecture Presentation Content (${file.originalname}):\n\n${slideText}${
              notesText ? `\n\nAdditional Teacher Notes:\n${notesText.slice(0, 15000)}` : ''
            }\n\n${promptInstructions}`,
          });
        } else if (isPpt) {
          const legacyText = extractLegacyPptText(file.buffer);
          if (legacyText.length < 50) {
            res.status(400).json({
              error:
                'Legacy binary .ppt text could not be reliably extracted. Please save the deck as .pptx or .pdf (or paste the notes) and try again.',
            });
            return;
          }
          parts.push({
            text: `Lecture Presentation Content (${file.originalname}):\n\n${legacyText}${
              notesText ? `\n\nAdditional Teacher Notes:\n${notesText.slice(0, 15000)}` : ''
            }\n\n${promptInstructions}`,
          });
        } else {
          res.status(400).json({
            error: 'Unsupported file format. Please upload a .pdf, .ppt, or .pptx file.',
          });
          return;
        }
      } else {
        parts.push({
          text: `Lecture Notes:\n\n${notesText.slice(0, 50000)}\n\n${promptInstructions}`,
        });
      }

      const ai = createGeminiClient();
      const response = await ai.models.generateContent({
        model: GEMINI_MODEL,
        contents: { parts },
        config: {
          thinkingConfig: { thinkingLevel: ThinkingLevel.LOW },
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              title: { type: Type.STRING },
              description: { type: Type.STRING },
              sourceSummary: { type: Type.STRING },
              questions: {
                type: Type.ARRAY,
                items: {
                  type: Type.OBJECT,
                  properties: {
                    type: {
                      type: Type.STRING,
                      enum: ['mcq', 'true_false', 'short_answer'],
                    },
                    prompt: { type: Type.STRING },
                    options: {
                      type: Type.ARRAY,
                      items: { type: Type.STRING },
                    },
                    correctAnswer: { type: Type.STRING },
                    explanation: { type: Type.STRING },
                  },
                  required: ['type', 'prompt', 'options', 'correctAnswer', 'explanation'],
                },
              },
            },
            required: ['title', 'description', 'sourceSummary', 'questions'],
          },
        },
      });

      const rawText = (response.text ?? '{}').trim();
      const parsed = JSON.parse(rawText) as {
        title?: string;
        description?: string;
        sourceSummary?: string;
        questions?: RawQuestion[];
      };

      const fallbackType = questionType === 'mixed' ? 'mcq' : questionType;
      const questions = (Array.isArray(parsed.questions) ? parsed.questions : [])
        .slice(0, 30)
        .map((q, idx) => sanitizeQuestion(q, idx, fallbackType));

      if (questions.length === 0) {
        res.status(502).json({
          error: 'The AI could not generate questions from this source. Please try again with richer lecture content.',
        });
        return;
      }

      res.json({
        title: String(parsed.title ?? 'Generated Lecture Quiz').trim().slice(0, 160),
        description: String(
          parsed.description ?? 'AI-generated assessment from lecture material.'
        )
          .trim()
          .slice(0, 500),
        sourceSummary: String(parsed.sourceSummary ?? notesText)
          .trim()
          .slice(0, 5500),
        questions,
      });
    } catch (error) {
      const formatted = formatGeminiError(error);
      res.status(formatted.status).json({ error: formatted.message });
    }
  });

  // 2. Regenerate a single question using the lecture context
  app.post('/api/quiz/regenerate', async (req, res) => {
    try {
      const {
        sourceSummary = '',
        title = '',
        difficulty = 'medium',
        questionType = 'mcq',
        existingPrompts = [],
        currentQuestion = '',
      } = req.body ?? {};

      const targetType = (
        ['mcq', 'true_false', 'short_answer'].includes(questionType)
          ? questionType
          : 'mcq'
      ) as 'mcq' | 'true_false' | 'short_answer';

      const typeRule =
        targetType === 'mcq'
          ? 'Return type "mcq" with 4 distinct options and "correctAnswer" matching one option verbatim.'
          : targetType === 'true_false'
            ? 'Return type "true_false" with options ["True", "False"] and "correctAnswer" set to "True" or "False".'
            : 'Return type "short_answer" with options [] and a concise model answer in "correctAnswer".';

      const prompt = `You are an expert educator replacing one quiz question.
Quiz Title: ${String(title).slice(0, 180)}
Difficulty: ${String(difficulty).toUpperCase()}
${typeRule}

Lecture Context:
${String(sourceSummary).slice(0, 6000) || 'Use the quiz topic and style from the existing questions.'}

Question being replaced (create a noticeably different, fresh question):
${String(currentQuestion).slice(0, 500)}

Existing questions to avoid duplicating:
${Array.isArray(existingPrompts) ? existingPrompts.slice(0, 30).map((p, i) => `${i + 1}. ${String(p).slice(0, 200)}`).join('\n') : ''}

Return one brand-new question object with a clear 1–2 sentence explanation.`;

      const ai = createGeminiClient();
      const response = await ai.models.generateContent({
        model: GEMINI_MODEL,
        contents: prompt,
        config: {
          thinkingConfig: { thinkingLevel: ThinkingLevel.LOW },
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              type: {
                type: Type.STRING,
                enum: ['mcq', 'true_false', 'short_answer'],
              },
              prompt: { type: Type.STRING },
              options: {
                type: Type.ARRAY,
                items: { type: Type.STRING },
              },
              correctAnswer: { type: Type.STRING },
              explanation: { type: Type.STRING },
            },
            required: ['type', 'prompt', 'options', 'correctAnswer', 'explanation'],
          },
        },
      });

      const parsed = JSON.parse((response.text ?? '{}').trim()) as RawQuestion;
      const sanitized = sanitizeQuestion(parsed, Math.floor(Math.random() * 1000), targetType);

      res.json({ question: sanitized });
    } catch (error) {
      const formatted = formatGeminiError(error);
      res.status(formatted.status).json({ error: formatted.message });
    }
  });

  // 3. Semantically grade Short Answer submissions via Gemini
  app.post('/api/quiz/grade', async (req, res) => {
    try {
      const items = Array.isArray(req.body?.items) ? req.body.items : [];
      if (items.length === 0) {
        res.json({ results: [] });
        return;
      }

      const trimmedItems = items.slice(0, 30).map((item: Record<string, unknown>) => ({
        questionId: String(item.questionId ?? '').slice(0, 100),
        prompt: String(item.prompt ?? '').slice(0, 500),
        correctAnswer: String(item.correctAnswer ?? '').slice(0, 300),
        explanation: String(item.explanation ?? '').slice(0, 400),
        studentAnswer: String(item.studentAnswer ?? '').trim().slice(0, 800),
      }));

      const normalizeShort = (s: string) =>
        s
          .trim()
          .toLowerCase()
          .replace(/[.,!?;:'"`]+$/g, '')
          .replace(/\s+/g, ' ');

      const instantResults = new Map<
        string,
        { questionId: string; isCorrect: boolean; feedback: string }
      >();
      const toGrade: typeof trimmedItems = [];

      for (const it of trimmedItems) {
        if (!it.studentAnswer) {
          instantResults.set(it.questionId, {
            questionId: it.questionId,
            isCorrect: false,
            feedback: 'No answer was submitted for this question.',
          });
        } else if (normalizeShort(it.studentAnswer) === normalizeShort(it.correctAnswer)) {
          instantResults.set(it.questionId, {
            questionId: it.questionId,
            isCorrect: true,
            feedback: 'Exact match with the expected concept.',
          });
        } else {
          toGrade.push(it);
        }
      }

      if (toGrade.length === 0) {
        res.json({
          results: trimmedItems.map((it: { questionId: string }) => instantResults.get(it.questionId)!),
        });
        return;
      }

      const ai = createGeminiClient();
      const response = await ai.models.generateContent({
        model: GEMINI_MODEL,
        contents: `You are a fair academic grader evaluating student Short Answer quiz responses.
Judge whether each student answer demonstrates correct conceptual understanding matching the model answer.
- Accept valid paraphrases, synonyms, and concise equivalents.
- Mark incorrect if it misses the core concept, is factually wrong, or is overly vague.
- Provide brief, constructive 1-sentence "feedback" for each item (max 200 characters).

Items to grade:
${JSON.stringify(toGrade)}`,
        config: {
          thinkingConfig: { thinkingLevel: ThinkingLevel.LOW },
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              results: {
                type: Type.ARRAY,
                items: {
                  type: Type.OBJECT,
                  properties: {
                    questionId: { type: Type.STRING },
                    isCorrect: { type: Type.BOOLEAN },
                    feedback: { type: Type.STRING },
                  },
                  required: ['questionId', 'isCorrect', 'feedback'],
                },
              },
            },
            required: ['results'],
          },
        },
      });

      const parsed = JSON.parse((response.text ?? '{}').trim()) as {
        results?: Array<{ questionId: string; isCorrect: boolean; feedback: string }>;
      };

      const gradedMap = new Map(
        (parsed.results ?? []).map((r) => [
          r.questionId,
          {
            questionId: r.questionId,
            isCorrect: Boolean(r.isCorrect),
            feedback: String(r.feedback ?? '').trim().slice(0, 260),
          },
        ])
      );

      const merged = trimmedItems.map((it: { questionId: string }) => {
        const instant = instantResults.get(it.questionId);
        if (instant) return instant;
        return (
          gradedMap.get(it.questionId) ?? {
            questionId: it.questionId,
            isCorrect: false,
            feedback: 'Unable to grade response automatically.',
          }
        );
      });

      res.json({ results: merged });
    } catch (error) {
      const formatted = formatGeminiError(error);
      res.status(formatted.status).json({ error: formatted.message });
    }
  });

  // Multer & API error handler
  app.use(
    (
      err: Error,
      _req: express.Request,
      res: express.Response,
      _next: express.NextFunction
    ) => {
      if (err instanceof multer.MulterError && err.code === 'LIMIT_FILE_SIZE') {
        res.status(413).json({
          error: 'File is too large. Please upload a PDF or PPT/PPTX under 25 MB.',
        });
        return;
      }
      res.status(500).json({ error: err.message || 'Server error' });
    }
  );

  // Mount Vite dev server in development, or static dist in production
  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
        hmr: false,
      },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      const indexFile = path.join(distPath, 'index.html');
      if (fs.existsSync(indexFile)) {
        res.sendFile(indexFile);
      } else {
        res.status(404).send('Build output not found.');
      }
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`QUIZLY server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer();
