import React from 'react';

export const LandingWorkflowIllustration: React.FC = () => (
  <svg
    width="360"
    height="156"
    viewBox="0 0 360 156"
    fill="none"
    aria-hidden="true"
    className="w-full max-w-[360px] h-auto"
  >
    {/* Subtle Dual-Identity Ambient Halos (Crimson left, Arctic Blue right) */}
    <ellipse cx="92" cy="78" rx="70" ry="44" fill="#C50337" fillOpacity="0.10" />
    <ellipse cx="268" cy="78" rx="76" ry="46" fill="#5F7F98" fillOpacity="0.14" />

    {/* Left: Teacher Source Deck (Deep Navy + Crimson Accent) */}
    <g transform="rotate(-5 22 30)">
      <rect
        x="16"
        y="30"
        width="82"
        height="94"
        rx="12"
        fill="#021C4F"
        fillOpacity="0.55"
        stroke="rgba(255,255,255,0.12)"
        strokeWidth="1.2"
      />
    </g>
    <rect
      x="28"
      y="24"
      width="86"
      height="98"
      rx="13"
      fill="#021C4F"
      stroke="rgba(244,246,251,0.22)"
      strokeWidth="1.25"
    />
    <rect x="39" y="36" width="30" height="13" rx="4.5" fill="#C50337" />
    <text
      x="54"
      y="45"
      textAnchor="middle"
      fill="#FFFFFF"
      fontSize="7"
      fontWeight="700"
      fontFamily="JetBrains Mono, monospace"
    >
      PDF
    </text>
    <rect
      x="73"
      y="36"
      width="29"
      height="13"
      rx="4.5"
      fill="rgba(255,255,255,0.08)"
      stroke="rgba(255,255,255,0.18)"
      strokeWidth="0.9"
    />
    <text
      x="87.5"
      y="45"
      textAnchor="middle"
      fill="#BDCAE2"
      fontSize="7"
      fontWeight="600"
      fontFamily="JetBrains Mono, monospace"
    >
      PPT
    </text>
    <rect x="39" y="58" width="60" height="5" rx="2.5" fill="#F4F6FB" fillOpacity="0.82" />
    <rect x="39" y="69" width="48" height="4" rx="2" fill="#8397BE" fillOpacity="0.65" />
    <rect x="39" y="78" width="54" height="4" rx="2" fill="#8397BE" fillOpacity="0.45" />
    <rect x="39" y="94" width="62" height="16" rx="5" fill="#C50337" fillOpacity="0.22" stroke="#C50337" strokeOpacity="0.55" strokeWidth="1" />
    <text
      x="70"
      y="104.5"
      textAnchor="middle"
      fill="#F4F6FB"
      fontSize="7"
      fontWeight="700"
      fontFamily="JetBrains Mono, monospace"
    >
      QZ84K2
    </text>

    {/* Center Connector Bridge */}
    <path
      d="M126 73H152M152 73L146 67.5M152 73L146 78.5"
      stroke="var(--qz-text-secondary)"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
    />

    {/* Right: Student Quiz & Instant Score (Arctic Blue Identity) */}
    <rect
      x="164"
      y="16"
      width="158"
      height="114"
      rx="16"
      fill="#0D1D2D"
      stroke="rgba(169,189,201,0.28)"
      strokeWidth="1.25"
    />
    <rect x="178" y="28" width="38" height="5" rx="2.5" fill="#5F7F98" />
    <rect x="276" y="27" width="30" height="7" rx="3.5" fill="#16314A" />
    <rect x="178" y="40" width="122" height="5.5" rx="2.75" fill="#E8EFF3" fillOpacity="0.9" />
    <rect x="178" y="50" width="90" height="4.5" rx="2.25" fill="#A9BDC9" fillOpacity="0.55" />

    <rect x="178" y="64" width="126" height="15" rx="6" fill="#16314A" fillOpacity="0.65" />
    <circle cx="188" cy="71.5" r="3" stroke="#5F7F98" strokeWidth="1.2" />
    <rect x="196" y="69.5" width="60" height="4" rx="2" fill="#A9BDC9" fillOpacity="0.6" />

    <rect
      x="178"
      y="84"
      width="126"
      height="16"
      rx="6"
      fill="#2E4F6B"
      stroke="#A9BDC9"
      strokeOpacity="0.55"
      strokeWidth="1.1"
    />
    <circle cx="188" cy="92" r="3.4" fill="#E8EFF3" />
    <rect x="196" y="90" width="76" height="4" rx="2" fill="#E8EFF3" />

    <rect x="178" y="105" width="126" height="14" rx="6" fill="#16314A" fillOpacity="0.5" />
    <circle cx="188" cy="112" r="3" stroke="#5F7F98" strokeWidth="1.2" />
    <rect x="196" y="110" width="48" height="4" rx="2" fill="#A9BDC9" fillOpacity="0.45" />

    {/* Floating Score Badge */}
    <rect
      x="292"
      y="94"
      width="50"
      height="46"
      rx="14"
      fill="#08131F"
      stroke="#A9BDC9"
      strokeOpacity="0.5"
      strokeWidth="1.3"
    />
    <circle cx="317" cy="112" r="10" stroke="rgba(232,239,243,0.16)" strokeWidth="2.4" />
    <circle
      cx="317"
      cy="112"
      r="10"
      stroke="#A9BDC9"
      strokeWidth="2.4"
      strokeDasharray="54 12"
      strokeLinecap="round"
    />
    <text
      x="317"
      y="132"
      textAnchor="middle"
      fill="#E8EFF3"
      fontSize="7.5"
      fontWeight="700"
      fontFamily="JetBrains Mono, monospace"
    >
      94%
    </text>
  </svg>
);

export const StudentWorkflowIllustration: React.FC = () => (
  <svg
    width="300"
    height="104"
    viewBox="0 0 300 104"
    fill="none"
    aria-hidden="true"
    className="w-full max-w-[300px] h-auto"
  >
    {/* Join Code Slots Pill */}
    <rect
      x="8"
      y="20"
      width="116"
      height="62"
      rx="14"
      fill="var(--qz-surface)"
      stroke="var(--qz-border-strong)"
      strokeWidth="1.2"
    />
    <text
      x="20"
      y="36"
      fill="var(--qz-text-muted)"
      fontSize="7"
      fontWeight="600"
      fontFamily="Inter, sans-serif"
    >
      JOIN CODE
    </text>
    {['Q', 'Z', '8', '4'].map((ch, idx) => (
      <g key={ch}>
        <rect
          x={20 + idx * 24}
          y="44"
          width="20"
          height="26"
          rx="6"
          fill="var(--qz-bg-secondary)"
          stroke="var(--qz-accent-border)"
          strokeWidth="1"
        />
        <text
          x={30 + idx * 24}
          y="61"
          textAnchor="middle"
          fill="var(--qz-text)"
          fontSize="10"
          fontWeight="700"
          fontFamily="JetBrains Mono, monospace"
        >
          {ch}
        </text>
      </g>
    ))}

    {/* Arrow */}
    <path
      d="M134 51H152M152 51L147 46.5M152 51L147 55.5"
      stroke="var(--qz-accent)"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
    />

    {/* Active Quiz Card */}
    <rect
      x="162"
      y="12"
      width="126"
      height="78"
      rx="14"
      fill="var(--qz-surface)"
      stroke="var(--qz-border-strong)"
      strokeWidth="1.2"
    />
    <rect x="174" y="24" width="76" height="5" rx="2.5" fill="var(--qz-text)" fillOpacity="0.85" />
    <rect x="174" y="36" width="100" height="14" rx="5" fill="#2E4F6B" stroke="#A9BDC9" strokeOpacity="0.5" strokeWidth="1" />
    <circle cx="183" cy="43" r="3" fill="#E8EFF3" />
    <rect x="191" y="41" width="54" height="4" rx="2" fill="#E8EFF3" />
    <rect x="174" y="55" width="100" height="13" rx="5" fill="var(--qz-bg-secondary)" />
    <circle cx="183" cy="61.5" r="2.5" stroke="var(--qz-text-muted)" strokeWidth="1.1" />
    <rect x="191" y="59.5" width="46" height="3.5" rx="1.75" fill="var(--qz-text-muted)" fillOpacity="0.6" />
    <rect x="174" y="74" width="44" height="4" rx="2" fill="var(--qz-success)" fillOpacity="0.8" />
  </svg>
);

export const TeacherWorkflowIllustration: React.FC = () => (
  <svg
    width="300"
    height="104"
    viewBox="0 0 300 104"
    fill="none"
    aria-hidden="true"
    className="w-full max-w-[300px] h-auto"
  >
    {/* Left: Lecture Slide Deck */}
    <rect
      x="10"
      y="18"
      width="92"
      height="68"
      rx="13"
      fill="#021C4F"
      stroke="rgba(244,246,251,0.22)"
      strokeWidth="1.2"
    />
    <rect x="22" y="29" width="28" height="12" rx="4" fill="#C50337" />
    <text
      x="36"
      y="37.5"
      textAnchor="middle"
      fill="#FFFFFF"
      fontSize="7"
      fontWeight="700"
      fontFamily="JetBrains Mono, monospace"
    >
      PPTX
    </text>
    <rect x="22" y="48" width="64" height="5" rx="2.5" fill="#F4F6FB" fillOpacity="0.85" />
    <rect x="22" y="58" width="50" height="4" rx="2" fill="#8397BE" fillOpacity="0.65" />
    <rect x="22" y="67" width="56" height="4" rx="2" fill="#8397BE" fillOpacity="0.45" />

    {/* Arrow */}
    <path
      d="M114 52H134M134 52L129 47.5M134 52L129 56.5"
      stroke="#C50337"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    />

    {/* Right: Published Quiz & Class Performance Bars */}
    <rect
      x="146"
      y="12"
      width="142"
      height="80"
      rx="14"
      fill="#021C4F"
      stroke="rgba(244,246,251,0.22)"
      strokeWidth="1.2"
    />
    <rect x="158" y="23" width="54" height="5" rx="2.5" fill="#F4F6FB" fillOpacity="0.88" />
    <rect x="242" y="21" width="34" height="11" rx="5.5" fill="#C50337" />
    <text
      x="259"
      y="28.5"
      textAnchor="middle"
      fill="#FFFFFF"
      fontSize="6.5"
      fontWeight="700"
      fontFamily="JetBrains Mono, monospace"
    >
      LIVE
    </text>
    {/* Class Analytics Bars */}
    <rect x="164" y="56" width="14" height="24" rx="4" fill="#1D3E80" />
    <rect x="184" y="46" width="14" height="34" rx="4" fill="#2A519E" />
    <rect x="204" y="38" width="14" height="42" rx="4" fill="#C50337" />
    <rect x="224" y="48" width="14" height="32" rx="4" fill="#2A519E" />
    <rect x="244" y="58" width="14" height="22" rx="4" fill="#1D3E80" />
    <path
      d="M168 48L191 40L211 33L231 41L251 50"
      stroke="#F4F6FB"
      strokeOpacity="0.7"
      strokeWidth="1.5"
      strokeLinecap="round"
    />
  </svg>
);
