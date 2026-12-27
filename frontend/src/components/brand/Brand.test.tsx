import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DevelopedBy } from './DevelopedBy'
import { HeroBanner } from './HeroBanner'
import { Logo } from './Logo'

describe('brand', () => {
  it('names the owner in the logo, the credit card and the banner', () => {
    render(
      <>
        <Logo />
        <DevelopedBy />
        <HeroBanner />
      </>,
    )

    expect(screen.getByText('by Hunar Karim')).toBeInTheDocument()
    expect(screen.getAllByText('Hunar Karim')).toHaveLength(2)
    expect(screen.getAllByText('Owner & Lead Developer')).toHaveLength(2)
    expect(screen.getAllByRole('img', { name: 'Logo Hunar Karim' }).length).toBeGreaterThan(0)
  })

  it('can render several marks without clashing gradient ids', () => {
    const { container } = render(
      <>
        <Logo />
        <DevelopedBy />
      </>,
    )

    const ids = [...container.querySelectorAll('linearGradient')].map((node) => node.id)
    expect(new Set(ids).size).toBe(ids.length)
  })
})
