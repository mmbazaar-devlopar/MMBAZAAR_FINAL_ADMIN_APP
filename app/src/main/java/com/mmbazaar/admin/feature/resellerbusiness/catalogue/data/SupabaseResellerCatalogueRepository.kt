package com.mmbazaar.admin.feature.resellerbusiness.catalogue.data
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain.ResellerCatalogueProduct
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
class SupabaseResellerCatalogueRepository(private val gateway:AuthenticatedSupabaseRestGateway) {
 suspend fun load():Pair<Pair<Boolean,Boolean>,List<ResellerCatalogueProduct>> {
  val r=gateway.executeAuthenticated(AuthenticatedSupabaseRequest("POST","/rest/v1/rpc/admin_get_reseller_catalogue","{}"));success(r.statusCode)
  val root=JSONObject(r.body);val items=root.optJSONArray("items")?:JSONArray()
  val result=(0 until items.length()).mapNotNull{i->items.optJSONObject(i)?.let(::map)}
  return (root.optBoolean("pricing_configured") to root.optBoolean("delivery_configured")) to result
 }
 suspend fun save(sector:String,id:String,supplier:String?,revision:String,title:String,brand:String,category:String,description:String,image:String?,base:BigDecimal,markup:BigDecimal?,delivery:BigDecimal?,published:Boolean) {
  val p=JSONObject().put("source_sector",sector).put("source_product_id",id).put("source_supplier_id",supplier).put("source_revision",revision).put("title",title).put("brand",brand).put("category",category).put("description",description).put("image_url",image).put("source_base_price",base).put("markup_percent",markup).put("delivery_charge_override",delivery).put("published",published).put("source_snapshot",JSONObject().put("contract_version",1))
  val r=gateway.executeAuthenticated(AuthenticatedSupabaseRequest("POST","/rest/v1/rpc/admin_save_reseller_catalogue_product",JSONObject().put("p_product",p).toString()));success(r.statusCode)
 }
 private fun map(j:JSONObject)=ResellerCatalogueProduct(j.optString("id"),j.optString("source_sector"),j.optString("source_product_id"),j.optString("source_supplier_id").takeIf{it.isNotBlank()},j.optString("source_revision"),j.optString("title"),j.optString("brand"),j.optString("category"),j.optString("description"),j.optString("image_url").takeIf{it.isNotBlank()},j.optString("source_base_price").toBigDecimalOrNull()?:BigDecimal.ZERO,j.optString("markup_percent").toBigDecimalOrNull(),j.optString("customer_price").toBigDecimalOrNull(),j.optString("delivery_charge_override").toBigDecimalOrNull(),j.optBoolean("published"))
 private fun success(code:Int){if(code !in 200..299)throw SupabaseHttpException(code,if(code==401||code==403)"রিসেলার ক্যাটালগ পরিবর্তনের অনুমতি নেই।" else "রিসেলার ক্যাটালগ সংরক্ষণ হয়নি (HTTP $code)।")}
}
