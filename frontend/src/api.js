const API = import.meta.env.VITE_API_URL || '/api'

export async function request(path,{token,method='GET',body,headers={}}={}){
  const isForm=typeof FormData!=='undefined'&&body instanceof FormData
  let response
  try{response=await fetch(API+path,{method,body:isForm?body:body==null?undefined:JSON.stringify(body),headers:{...(body!=null&&!isForm?{'Content-Type':'application/json'}:{}),...(token?{Authorization:`Bearer ${token}`}:{ }),...headers}})}
  catch{throw new Error('Could not reach Gather. Check that the API and MySQL are running, then retry.')}
  const data=response.status===204?null:await response.json().catch(()=>null)
  if(!response.ok)throw new Error(data?.message||`Request failed (${response.status})`)
  return data
}

export const imageUrl=value=>!value?'':value.startsWith('http')?value:value
export const formatDate=value=>new Intl.DateTimeFormat(undefined,{weekday:'short',month:'short',day:'numeric',year:'numeric'}).format(new Date(value))
export const formatTime=value=>new Intl.DateTimeFormat(undefined,{hour:'numeric',minute:'2-digit'}).format(new Date(value))
