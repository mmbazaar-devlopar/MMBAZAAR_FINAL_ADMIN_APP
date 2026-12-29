package com.mmbazaar.admin.feature.resellerbusiness.policy.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.policy.domain.ResellerPolicySettings
import org.json.JSONObject
import java.math.BigDecimal

/** Reseller-only repository. It has no dependency on Own or Supplier business code. */
class SupabaseResellerPolicyRepository(private val gateway:AuthenticatedSupabaseRestGateway) {
 suspend fun load():ResellerPolicySettings {
  val r=gateway.executeAuthenticated(AuthenticatedSupabaseRequest("POST","/rest/v1/rpc/admin_get_reseller_policy_settings","{}"))
  success(r.statusCode)
  val j=JSONObject(r.body)
  fun dec(k:String)=if(j.isNull(k)) null else runCatching{j.get(k).toString().toBigDecimal()}.getOrNull()
  fun str(k:String)=if(j.isNull(k)) null else j.optString(k).takeIf{it.isNotBlank()}
  return ResellerPolicySettings(dec("pricing_min_percent"),dec("pricing_max_percent"),str("pricing_scope"),
   dec("default_markup_percent"),str("delivery_charge_scope"),dec("default_delivery_charge"),
   str("payout_eligibility_event"),if(j.isNull("payout_waiting_days"))null else j.optInt("payout_waiting_days"),
   j.optBoolean("pricing_configured"),j.optBoolean("delivery_configured"),j.optBoolean("payout_configured"))
 }
 suspend fun savePricing(min:BigDecimal,max:BigDecimal,scope:String,value:BigDecimal)=save("pricing",
  JSONObject().put("pricing_min_percent",min).put("pricing_max_percent",max).put("pricing_scope",scope).put("default_markup_percent",value))
 suspend fun saveDelivery(scope:String,amount:BigDecimal)=save("delivery",
  JSONObject().put("delivery_charge_scope",scope).put("default_delivery_charge",amount))
 suspend fun savePayout(event:String,days:Int)=save("payout",
  JSONObject().put("payout_eligibility_event",event).put("payout_waiting_days",days))
 private suspend fun save(section:String,settings:JSONObject) {
  val r=gateway.executeAuthenticated(AuthenticatedSupabaseRequest("POST","/rest/v1/rpc/admin_save_reseller_policy_settings",
   JSONObject().put("p_section",section).put("p_settings",settings).toString()))
  success(r.statusCode)
 }
 private fun success(code:Int){if(code !in 200..299)throw SupabaseHttpException(code,if(code==401||code==403)"Reseller policy পরিবর্তনের অনুমতি নেই।" else "Reseller policy সংরক্ষণ হয়নি (HTTP $code)।")}
}
