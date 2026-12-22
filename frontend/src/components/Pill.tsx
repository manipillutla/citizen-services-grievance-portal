/** Status is always written out; colour only reinforces it (design: matrix §22.2). */
export default function Pill({ children, tone }: { children: string; tone?: 'amber' | 'green' | 'red' }) {
  return <span className={tone ? `pill ${tone}` : 'pill'}>{children}</span>
}

export function ActivePill({ active }: { active: boolean }) {
  return active ? <Pill tone="green">Active</Pill> : <Pill tone="red">Inactive</Pill>
}
