import { useId } from 'react'

interface LogoMarkProps {
  size?: number
  className?: string
}

/** Shield with the HK monogram; the gradient ids are unique so the mark can appear several times. */
export function LogoMark({ size = 40, className = '' }: LogoMarkProps) {
  const id = useId()
  const fill = `${id}-fill`
  const shine = `${id}-shine`
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 64 64"
      role="img"
      aria-label="Logo Hunar Karim"
      className={`shrink-0 ${className}`}
      style={{ filter: 'drop-shadow(0 6px 16px rgba(99, 102, 241, 0.55))' }}
    >
      <defs>
        <linearGradient id={fill} x1="8" y1="4" x2="56" y2="62" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#6366f1" />
          <stop offset="0.55" stopColor="#8b5cf6" />
          <stop offset="1" stopColor="#22d3ee" />
        </linearGradient>
        <linearGradient id={shine} x1="32" y1="4" x2="32" y2="40" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#ffffff" stopOpacity="0.38" />
          <stop offset="1" stopColor="#ffffff" stopOpacity="0" />
        </linearGradient>
      </defs>
      <path
        d="M32 3 56 12.5V30c0 15.2-10 26.4-24 31C18 56.4 8 45.2 8 30V12.5Z"
        fill={`url(#${fill})`}
      />
      <path
        d="M32 3 56 12.5V30c0 15.2-10 26.4-24 31C18 56.4 8 45.2 8 30V12.5Z"
        fill={`url(#${shine})`}
      />
      <path
        d="M32 6.2 53 14.5V30c0 13.6-8.8 23.7-21 28.100C19.8 53.700 11 43.6 11 30V14.5Z"
        fill="none"
        stroke="#fff"
        strokeOpacity="0.28"
        strokeWidth="1"
      />
      <g fill="none" stroke="#fff" strokeWidth="4.4" strokeLinecap="round" strokeLinejoin="round">
        <path d="M18 23v19M18 32.500h11M29 23v19" />
        <path d="M36 23v19M36 33.500 46.500 23M40 31.500 47 42" />
      </g>
    </svg>
  )
}

interface LogoProps {
  size?: number
  /** Shows the wordmark next to the mark. */
  showText?: boolean
}

export function Logo({ size = 44, showText = true }: LogoProps) {
  return (
    <div className="flex items-center gap-3 text-left">
      <LogoMark size={size} />
      {showText && (
        <div>
          <p className="text-sm font-bold leading-tight tracking-tight text-white">
            Versicherungsplattform
          </p>
          <p className="mt-0.5 bg-gradient-to-r from-indigo-300 via-violet-300 to-cyan-300 bg-clip-text text-xs font-semibold tracking-wide text-transparent">
            by Hunar Karim
          </p>
        </div>
      )}
    </div>
  )
}
