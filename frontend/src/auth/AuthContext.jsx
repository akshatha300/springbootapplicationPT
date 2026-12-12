import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { request } from '../api'

const AuthContext=createContext(null)
export function AuthProvider({children}){
  const [session,setSession]=useState(()=>{try{return JSON.parse(localStorage.getItem('gather'))}catch{return null}})
  const token=session?.token
  useEffect(()=>{let active=true;if(!token)return;request('/users/me',{token}).then(user=>{if(!active)return;const next={...session,user};localStorage.setItem('gather',JSON.stringify(next));setSession(next)}).catch(e=>{if(active&&/401|403/.test(e.message)){localStorage.removeItem('gather');setSession(null)}});return()=>{active=false}},[token])
  const value=useMemo(()=>({session,user:session?.user||null,token,async authenticate(mode,form){const result=await request(`/auth/${mode}`,{method:'POST',body:form});const next={token:result.token,user:result.user};localStorage.setItem('gather',JSON.stringify(next));setSession(next);return result.user},logout(){localStorage.removeItem('gather');setSession(null)}}),[session,token])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
export const useAuth=()=>useContext(AuthContext)
