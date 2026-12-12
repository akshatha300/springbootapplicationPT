import { Navigate,Route,Routes,useLocation } from 'react-router-dom'
import { useAuth } from './auth/AuthContext'
import { EventEditor } from './components/EventEditor'
import { Layout } from './components/Layout'
import { AdminPage } from './pages/AdminPage'
import { AuthPage } from './pages/AuthPage'
import { DashboardPage } from './pages/DashboardPage'
import { DiscoverPage } from './pages/DiscoverPage'
import { EventDetailPage } from './pages/EventDetailPage'
import { HomePage } from './pages/HomePage'
import { OrganizerPage } from './pages/OrganizerPage'

function RequireAuth({roles,children}){
  const {token,user}=useAuth(),location=useLocation()
  if(!token)return <Navigate to={`/login?next=${encodeURIComponent(location.pathname+location.search)}`} replace/>
  if(!user)return <div className="route-loading">Loading your account…</div>
  if(roles&&!roles.includes(user.role))return <main className="page-wrap"><div className="empty-panel"><span className="empty-icon">⌑</span><h2>This workspace is for another role</h2><p>Your account is currently a {user.role.toLowerCase()}. Contact an administrator if you need more access.</p><Navigate to="/dashboard" replace/></div></main>
  return children
}
function NotFound(){return <main className="page-wrap"><div className="empty-panel"><span className="empty-icon">404</span><h2>This plan took a different turn</h2><p>That page isn't here, but something good might be happening nearby.</p><a className="button button-dark" href="/discover">Back to discover ↗</a></div></main>}
export default function App(){return <Routes><Route element={<Layout/>}><Route index element={<HomePage/>}/><Route path="discover" element={<DiscoverPage/>}/><Route path="events/:id" element={<EventDetailPage/>}/><Route path="login" element={<AuthPage mode="login"/>}/><Route path="register" element={<AuthPage mode="register"/>}/><Route path="dashboard" element={<RequireAuth><DashboardPage/></RequireAuth>}/><Route path="organizer" element={<RequireAuth roles={['ORGANIZER','ADMIN']}><OrganizerPage/></RequireAuth>}/><Route path="organizer/events/new" element={<RequireAuth roles={['ORGANIZER','ADMIN']}><EventEditor/></RequireAuth>}/><Route path="organizer/events/:id/edit" element={<RequireAuth roles={['ORGANIZER','ADMIN']}><EventEditor/></RequireAuth>}/><Route path="admin" element={<RequireAuth roles={['ADMIN']}><AdminPage/></RequireAuth>}/><Route path="*" element={<NotFound/>}/></Route></Routes>}
