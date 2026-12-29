package com.mmbazaar.admin.feature.resellerbusiness.catalogue.presentation
import android.content.Context
import android.graphics.Color
import android.widget.*
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain.ResellerCatalogueState
class ResellerCatalogueView(context:Context,private val actions:Actions):ScrollView(context) {
 interface Actions{fun reload();fun syncSources();fun save(sector:String,id:String,supplier:String,revision:String,title:String,brand:String,category:String,description:String,image:String,base:String,markup:String,delivery:String,published:Boolean)}
 private val body=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(24))}
 private val status=TextView(context).apply{textSize=13f}
 private val list=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL}
 private val fields=mutableListOf<EditText>();private val sector=Spinner(context);private val publish=CheckBox(context).apply{text="Reseller App ও Website-এ প্রকাশ করুন"}
 init{setFillViewport(true);addView(body);body.addView(TextView(context).apply{text="রিসেলার ক্যাটালগ";textSize=21f;setTextColor(Color.rgb(15,23,42));setTypeface(typeface,1)});body.addView(status)
  sector.adapter=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,listOf("Own Business","Supplier Business"));body.addView(label("Source Business"));body.addView(sector)
  listOf("Source Product ID","Source Revision / Version","Supplier ID (Supplier হলে)","Product Title","Brand","Category","Description","Image URL","Source Base / Supply Price","Reseller Markup %","Delivery Charge Override (optional)").forEach{hint->body.addView(label(hint));val f=EditText(context).apply{this.hint=hint};fields+=f;body.addView(f)}
  body.addView(publish);body.addView(Button(context).apply{text="ক্যাটালগ সংরক্ষণ";isAllCaps=false;setOnClickListener{val v=fields.map{it.text.toString().trim()};actions.save(if(sector.selectedItemPosition==0)"own_business" else "supplier_business",v[0],v[2],v[1],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10],publish.isChecked)}})
  body.addView(Button(context).apply{text="Own + Supplier থেকে পণ্য Sync";isAllCaps=false;setOnClickListener{actions.syncSources()}});body.addView(Button(context).apply{text="রিফ্রেশ";isAllCaps=false;setOnClickListener{actions.reload()}});body.addView(TextView(context).apply{text="সংরক্ষিত পণ্য";textSize=18f;setTextColor(Color.BLACK)});body.addView(list)}
 fun render(s:ResellerCatalogueState){status.text=when{ s.loading->"লোড হচ্ছে…";s.saving->"সংরক্ষণ হচ্ছে…";s.error!=null->s.error;else->"Pricing: ${if(s.pricingConfigured)"Configured" else "Not configured"} · Delivery: ${if(s.deliveryConfigured)"Configured" else "Not configured"}\n${s.message.orEmpty()}"};list.removeAllViews();s.products.forEach{p->list.addView(TextView(context).apply{text="${p.title}\n${p.sourceSector} · ${p.sourceProductId} · Base ৳${p.sourceBasePrice} · Markup ${p.markupPercent?: "—"}% · Customer ৳${p.customerPrice?: "—"} · ${if(p.published)"Published" else "Draft"}";textSize=14f;setTextColor(Color.rgb(30,41,59));setPadding(dp(10),dp(12),dp(10),dp(12))})}}
 private fun label(t:String)=TextView(context).apply{text=t;textSize=13f;setTextColor(Color.rgb(71,85,105))}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
