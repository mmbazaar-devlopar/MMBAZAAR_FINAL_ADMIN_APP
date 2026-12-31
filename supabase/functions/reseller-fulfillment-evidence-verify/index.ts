import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"POST, OPTIONS"};
const reply=(body:unknown,status=200)=>new Response(JSON.stringify(body),{status,headers:{...cors,"Content-Type":"application/json"}});
const BUCKET="reseller-fulfillment-evidence",MAX_BYTES=10*1024*1024;
const MIME=new Set(["application/pdf","image/jpeg","image/png","image/webp","text/csv","text/plain"]);
const TYPES=new Set(["packing_proof","dispatch_proof","courier_receipt","delivery_proof","failed_delivery_proof","return_proof","other"]);
function hex(bytes:ArrayBuffer):string{return [...new Uint8Array(bytes)].map(v=>v.toString(16).padStart(2,"0")).join("");}
Deno.serve(async(req:Request)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="POST")return reply({error:"POST required"},405);
 const authorization=req.headers.get("Authorization")||"";
 if(!authorization.startsWith("Bearer "))return reply({error:"Authentication required"},401);
 const url=Deno.env.get("SUPABASE_URL")||"",anon=Deno.env.get("SUPABASE_ANON_KEY")||"",service=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")||"";
 if(!url||!anon||!service)return reply({error:"Reseller fulfilment evidence is not configured"},500);
 const user=createClient(url,anon,{global:{headers:{Authorization:authorization}},auth:{persistSession:false,autoRefreshToken:false}});
 const {data:auth,error:authError}=await user.auth.getUser();
 if(authError||!auth.user)return reply({error:"Valid authenticated user required"},401);
 let body:Record<string,unknown>;try{body=await req.json();}catch{return reply({error:"Invalid JSON"},400);}
 const requestId=String(body.request_id||"").trim(),orderId=String(body.order_id||"").trim(),resellerId=String(body.reseller_id||"").trim();
 const path=String(body.storage_object_path||"").trim(),file=String(body.file_name||"").trim(),mime=String(body.mime_type||"").trim().toLowerCase();
 const sha=String(body.sha256||"").trim().toLowerCase(),type=String(body.evidence_type||"").trim(),note=String(body.note||"").trim();
 if(!/^[0-9a-f-]{36}$/i.test(requestId)||!/^[0-9a-f-]{36}$/i.test(orderId)||!/^[0-9a-f-]{36}$/i.test(resellerId))return reply({error:"Invalid order/reseller identifier"},400);
 if(!path.startsWith(`reseller-fulfillment/${orderId}/`)||path.includes("..")||path.startsWith("/"))return reply({error:"Evidence path is outside this order"},400);
 if(!file||file.length>240||!MIME.has(mime)||!/^[0-9a-f]{64}$/.test(sha)||!TYPES.has(type)||note.length>2000)return reply({error:"Evidence metadata is invalid"},400);
 const {data:access,error:accessError}=await user.rpc("admin_get_reseller_fulfillment_evidence_access",{p_order_id:orderId});
 if(accessError||!access||access.order_id!==orderId||access.reseller_id!==resellerId)return reply({error:"Reseller order access denied"},403);
 const {data:blob,error:downloadError}=await user.storage.from(BUCKET).download(path);
 if(downloadError||!blob)return reply({error:"Private evidence object could not be read"},403);
 if(blob.size<1||blob.size>MAX_BYTES)return reply({error:"Evidence size outside allowed range"},413);
 const actual=hex(await crypto.subtle.digest("SHA-256",await blob.arrayBuffer()));
 if(actual!==sha)return reply({error:"Evidence SHA-256 mismatch"},409);
 const admin=createClient(url,service,{auth:{persistSession:false,autoRefreshToken:false}});
 const {data:evidence,error:registerError}=await admin.rpc("admin_register_reseller_fulfillment_evidence",{
  p_request_id:requestId,p_order_id:orderId,p_reseller_id:resellerId,p_evidence_type:type,p_file_name:file,
  p_mime_type:mime,p_byte_size:blob.size,p_sha256:actual,p_storage_object_path:path,p_note:note,p_uploaded_by:auth.user.id
 });
 if(registerError||!evidence)return reply({error:"Evidence registration failed"},409);
 return reply({evidence,sha256_verified:true});
});
