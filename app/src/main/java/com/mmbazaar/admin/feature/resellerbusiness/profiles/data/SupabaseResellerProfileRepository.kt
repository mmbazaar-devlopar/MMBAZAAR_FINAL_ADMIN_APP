package com.mmbazaar.admin.feature.resellerbusiness.profiles.data
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfile
import org.json.JSONArray
import org.json.JSONObject
class SupabaseResellerProfileRepository(private val gateway:AuthenticatedSupabaseRestGateway){
 suspend fun load():List<ResellerProfile>{
  val r=gateway.executeAuthenticated(AuthenticatedSupabaseRequest("POST","/rest/v1/rpc/admin_get_reseller_profiles","{}"))
  success(r.statusCode);val a=JSONObject(r.body).optJSONArray("items")?:JSONArray()
  return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{j->ResellerProfile(j.optString("id"),j.optString("display_name"),j.optString("phone"),j.optString("whatsapp"),j.optString("email"),j.optString("address"),j.optString("status","pending"),j.optString("admin_notes"))}}
 }
 suspend fun save(p:ResellerProfile){
  val data=JSONObject().put("id",p.id.takeIf{it.isNotBlank()}).put("display_name",p.displayName).put("phone",p.phone).put("whatsapp",p.whatsapp).put("email",p.email).put("address",p.address).put("status",p.status).put("admin_notes",p.adminNotes)
  val r=gateway.executeAuthenticated(AuthenticatedSupabaseRequest("POST","/rest/v1/rpc/admin_save_reseller_profile",JSONObject().put("p_profile",data).toString()));success(r.statusCode)
 }
 private fun success(code:Int){if(code !in 200..299)throw SupabaseHttpException(code,if(code==401||code==403)"রিসেলার প্রোফাইল পরিচালনার অনুমতি নেই।" else "রিসেলার প্রোফাইল সংরক্ষণ হয়নি (HTTP $code)।")}
}
