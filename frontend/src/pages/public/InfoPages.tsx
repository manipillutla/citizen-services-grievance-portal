import SupportPanel from './SupportPanel'
import { Link } from 'react-router-dom'
import { useAuth } from '../../auth/AuthContext'
import { primaryRole } from '../../layout/navConfig'
import PageHeader from '../../components/PageHeader'
import { usePageTitle } from '../../components/usePageTitle'
import { CatalogueState, useCatalogue } from './CategoryList'

function Page({ eyebrow, title, subtitle, narrow, children }: { eyebrow: string; title: string; subtitle: string; narrow?: boolean; children: React.ReactNode }) {
  usePageTitle(title)
  return (
    <div className={narrow ? 'pwrap narrow' : 'pwrap'}>
      <PageHeader eyebrow={eyebrow} title={title} subtitle={subtitle} />
      {children}
    </div>
  )
}

/** Frame PUB-002. */
export function AboutPage() {
  return (
    <Page eyebrow="About" title="About CivicConnect" subtitle="A demonstration of how a local service-complaint portal can work.">
      <div className="row">
        <div className="card" style={{ flex: 2 }}>
          <b>Purpose</b>
          <p className="muted">CivicConnect shows how citizens can report issues with local public services, follow progress and review resolutions — and how staff can manage the work.</p>
          <p className="muted">It is a portfolio project. It is not an official service and does not represent any government body.</p>
        </div>
        <div className="card">
          <b>Who uses it</b>
          <div className="kv"><span>Citizens</span><b>Report and track</b></div>
          <div className="kv"><span>Officers</span><b>Resolve complaints</b></div>
          <div className="kv"><span>Managers</span><b>Assign and monitor</b></div>
          <div className="kv"><span>Administrators</span><b>Configure the portal</b></div>
        </div>
      </div>
      <div className="row" style={{ marginTop: 18 }}>
        <div className="card"><b>Transparent by design</b><p className="muted">Every status change is recorded and visible to the citizen.</p></div>
        <div className="card"><b>Accessible</b><p className="muted">Keyboard friendly, clear labels, good contrast.</p></div>
        <div className="card"><b>Private</b><p className="muted">No real personal data is used in this demo.</p></div>
      </div>
    </Page>
  )
}

/** The directory consolidates the former Services and Categories pages. */
export function ServicesPage() {
  const { state, reload } = useCatalogue()
  const { status, user, workspace } = useAuth()
  const citizen = status === 'authenticated' && (workspace ?? primaryRole(user?.roles ?? [])) === 'CITIZEN'
  return (
    <Page eyebrow="Services" title="Service directory" subtitle="Browse available complaint categories and subcategories.">
      <CatalogueState state={state} reload={reload}>
        {(categories) => <div className="pgrid">{categories.map(c => <section key={c.id} className="card" aria-labelledby={`cat-${c.id}`}>
          <h3 id={`cat-${c.id}`}>{c.name}</h3>
          {c.description&&<p className="muted">{c.description}</p>}
          {c.subcategories.length ? <ul style={{margin:0,paddingLeft:18,fontSize:13}}>{c.subcategories.map(s=><li key={s.id}>{s.name}</li>)}</ul> : <p className="muted">No subcategories available.</p>}
        </section>)}</div>}
      </CatalogueState>
      <div className="form-actions">{citizen ? <Link className="btn" to="/complaints/new">Submit a complaint</Link> : status==='anonymous' ? <><Link className="btn" to="/login">Log in to submit</Link><Link className="btn2" to="/register">Create an account</Link></> : null}</div>
    </Page>
  )
}

const STAGES = ['Submitted', 'Under review', 'Assigned', 'In progress', 'Resolved', 'Closed']

/** Frame PUB-005. */
export function HowItWorksPage() {
  return (
    <Page eyebrow="Process" title="How a complaint is handled" subtitle="The current workflow from submission to closure.">
      <ol className="flowline" aria-label="Complaint stages" style={{ listStyle: 'none', padding: 0 }}>
        {STAGES.map((stage, i) => (
          <li key={stage} style={{ display: 'contents' }}>
            {i > 0 && <span className="arr" aria-hidden="true">→</span>}
            <span className="node"><small>STEP {i + 1}</small>{stage}</span>
          </li>
        ))}
      </ol>
      <div className="row">
        <div className="card"><b>If we need more information</b><p className="muted">An authorised staff member may request clarification. Sign in to your complaint to reply.</p></div>
        <div className="card"><b>If the problem returns</b><p className="muted">For a resolved or closed complaint, you can request reopening with a reason within 14 days of resolution, up to two times.</p></div>
        <div className="card"><b>Response times</b><p className="muted">Demonstration response and resolution targets use configured business hours. Sign in to see the deadlines for your complaint.</p></div>
      </div>
    </Page>
  )
}

/** Support is delivered through the authenticated support inbox, not a fictitious phone or email. */
export function ContactPage() {
  return <Page eyebrow="Support" title="Help & support" subtitle="Get help using the portal." narrow>
    <p>For common questions, visit the <Link to="/faq">FAQ</Link>.</p>
    <SupportPanel/>
  </Page>
}

const FAQS: [string, string][] = [
  ['Is this an official government service?', 'No. It is a portfolio demonstration with synthetic data.'],
  ['Do I need an account?', 'Yes. A free citizen account lets you submit and track complaints privately.'],
  ['What files can I attach?', 'After submission, attach up to ten JPEG, PNG or PDF files, at most 5 MB each. Uploads can be retried from the complaint details.'],
  ['How do I track a complaint?', 'Log in and open your complaints, or use the reference number you received.'],
  ['Can I reopen a complaint?', 'Yes. Sign in, open the resolved or closed complaint and select Reopen complaint within 14 days of resolution (maximum two citizen reopenings).'],
  ['Who can see my complaint?', 'You, authorised staff and audited Super Admins.'],
]

/** Frame PUB-007. */
export function FaqPage() {
  return (
    <Page eyebrow="FAQ" title="Frequently asked questions" subtitle="Quick answers about using the portal." narrow>
      <div className="faq">
        {FAQS.map(([q, a]) => <details key={q}><summary>{q}</summary><p>{a}</p></details>)}
      </div>
    </Page>
  )
}

/** Frame PUB-008. */
export function PrivacyPage() {
  return (
    <Page eyebrow="Privacy" title="Privacy and demo data" subtitle="How this demonstration handles information." narrow>
      <div className="card prose">
        <h2>Synthetic data only</h2><p>Please do not enter real personal information. Use made-up names, addresses and details.</p>
        <h2>What is stored</h2><p>Account details, complaints and an audit history of actions — all kept in a demo database.</p>
        <h2>Who can see it</h2><p>Citizens see only their own complaints. Staff see only complaints they are authorised to handle.</p>
        <h2>Sensitive information</h2><p>Do not include Aadhaar numbers, bank details or other sensitive identifiers in a complaint.</p>
        <h2>Sessions</h2><p>A secure session keeps you signed in. It ends when you sign out.</p>
      </div>
    </Page>
  )
}

/** Frame PUB-009. */
export function TermsPage() {
  return (
    <Page eyebrow="Terms" title="Terms of use" subtitle="Rules for using the demonstration portal." narrow>
      <div className="card prose">
        <h2>Demonstration service</h2><p>This portal is a demonstration and is not an official government service.</p>
        <h2>Acceptable use</h2><p>Use only synthetic, respectful and lawful demonstration content. Do not enter other people’s private information.</p>
        <h2>Your responsibilities</h2><p>Keep your sign-in details private and sign out on shared devices.</p>
        <h2>Changes</h2><p>The portal and these terms may change as the project develops.</p>
      </div>
    </Page>
  )
}
