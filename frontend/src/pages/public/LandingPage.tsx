import { Link } from 'react-router-dom'
import { usePageTitle } from '../../components/usePageTitle'
import { CatalogueState, CategoryCards, useCatalogue } from './CategoryList'

const STEPS = [
  ['Register & log in', 'Create a free citizen account.'],
  ['Submit a complaint', 'Choose a category, describe the problem and add the location.'],
  ['Track progress', 'Follow the status and view the complaint timeline.'],
  ['Confirm the outcome', 'Review the resolution and confirm closure.'],
]

/** Frame PUB-001. */
export default function LandingPage() {
  usePageTitle('Report local issues')
  const { state, reload } = useCatalogue()
  return (
    <>
      <section className="hero" aria-labelledby="hero-heading">
        <div className="hero-text">

          <h1 className="h1" id="hero-heading">Report local issues.<br />Follow every step.</h1>
          <p className="muted lead">Submit a complaint about roads, water, lighting, drainage and more — then track progress and review the outcome.</p>
          <div className="form-actions">
            <Link className="btn" to="/login">＋ Submit a complaint</Link>
            <Link className="btn2" to="/register">Create an account</Link>
          </div>
        </div>
        <aside className="herocard" aria-label="Track your complaint">
          <b>Track your complaint</b>
          <p className="muted">Already submitted a complaint? Log in to see where it stands. Public pages never show private complaint details.</p>
          <Link className="btn btn-block" to="/login">Log in to track</Link>
        </aside>
      </section>

      <div className="pwrap">
        <div className="eyebrow">Services</div>
        <h2 className="h1" style={{ fontSize: 28 }}>What you can report</h2>
        <CatalogueState state={state} reload={reload}>
          {(categories) => (
            <>
              <CategoryCards categories={categories} limit={7} />
              <p style={{ marginTop: 18 }}><Link to="/services"><b>View service directory →</b></Link></p>
            </>
          )}
        </CatalogueState>

        <div className="eyebrow" style={{ marginTop: 46 }}>How it works</div>
        <h2 className="h1" style={{ fontSize: 28 }}>From report to resolution</h2>
        <div className="pgrid">
          {STEPS.map(([title, text], i) => (
            <div key={title} className="card pstep"><span className="dot" aria-hidden="true">{i + 1}</span><div><b>{title}</b><p className="muted" style={{ fontSize: 12, margin: '4px 0 0' }}>{text}</p></div></div>
          ))}
        </div>

        <div className="eyebrow" style={{ marginTop: 46 }}>FAQ</div>
        <div className="pgrid">
          <div className="card"><b>Is this an official government service?</b><p className="muted" style={{ fontSize: 12 }}>No. It is a demonstration project using synthetic data.</p></div>
          <div className="card"><b>How do I know my complaint was received?</b><p className="muted" style={{ fontSize: 12 }}>You get a reference number immediately.</p></div>
          <div className="card"><b>Who can see my complaint?</b><p className="muted" style={{ fontSize: 12 }}>You, authorised staff and audited Super Admins.</p></div>
        </div>
        <p style={{ marginTop: 14 }}><Link to="/faq">All frequently asked questions →</Link></p>
      </div>
    </>
  )
}
