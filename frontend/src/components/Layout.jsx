import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export function Layout(){
  const {user,logout}=useAuth()
  const canHost=['ORGANIZER','ADMIN'].includes(user?.role),dashboard=user?.role==='ADMIN'?'/admin':user?.role==='ORGANIZER'?'/organizer':'/dashboard'
  return <div className="app-shell"><header className="site-header"><Link className="brand" to="/"><span className="brand-mark">g</span><span>gather<span className="brand-dot">.</span></span></Link><nav className="main-nav"><NavLink to="/discover">Discover</NavLink><a href="/#categories">Categories</a><a href="/#about">About</a></nav><div className="header-actions"><Link className="button button-quiet host-link" to={!user?'/register':canHost?dashboard:'/dashboard'}>{!user?'Host an event':canHost?'Workspace':'Host access'}</Link>{user?<><Link className="avatar-link" to={dashboard} title="Open dashboard">{user.name?.[0]?.toUpperCase()}</Link><button className="button button-outline button-sm" onClick={logout}>Sign out</button></>:<><Link className="button button-quiet" to="/login">Log in</Link><Link className="button button-dark button-sm" to="/register">Get started <span>↗</span></Link></>}</div></header><Outlet/><footer className="site-footer" id="about"><Link className="brand" to="/"><span className="brand-mark">g</span><span>gather<span className="brand-dot">.</span></span></Link><span>Make room for a little more life.</span><span>© Gather · Find your people</span></footer></div>
}

export function PageShell({eyebrow,title,children,actions}){return <main className="page-wrap"><div className="page-heading"><div><div className="eyebrow"><i/>{eyebrow}</div><h1>{title}</h1></div>{actions&&<div className="page-heading-actions">{actions}</div>}</div>{children}</main>}
export function Spinner({label='Loading'}){return <div className="loading-state"><span className="spinner"/><span>{label}…</span></div>}
export function ErrorMessage({message,onRetry}){return <div className="notice notice-error" role="alert"><span>{message}</span>{onRetry&&<button className="button button-outline button-sm" onClick={onRetry}>Try again</button>}</div>}
