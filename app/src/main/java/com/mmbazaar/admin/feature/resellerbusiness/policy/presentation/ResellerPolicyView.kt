package com.mmbazaar.admin.feature.resellerbusiness.policy.presentation

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView

class ResellerPolicyView(context:Context,private val actions:Actions):ScrollView(context){
 interface Actions{fun reload();fun pricing(min:String,max:String,scope:String,value:String);fun delivery(scope:String,amount:String);fun payout(event:String,days:String)}
 private val root=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(14),dp(16),dp(28))}
 private val min=field("সর্বনিম্ন মার্কআপ (%)");private val max=field("সর্বোচ্চ মার্কআপ (%)");private val markup=field("ডিফল্ট মার্কআপ (%)")
 private val priceScope=spinner(listOf("global" to "সবার জন্য একই","per_reseller" to "প্রতি রিসেলার","per_product" to "প্রতি পণ্য","per_reseller_product" to "রিসেলার ও পণ্যভিত্তিক"))
 private val deliveryScope=spinner(listOf("per_product" to "প্রতি পণ্য","per_order" to "প্রতি অর্ডার"));private val delivery=field("ডিফল্ট ডেলিভারি চার্জ (৳)")
 private val payoutEvent=spinner(listOf("order_confirmed" to "অর্ডার নিশ্চিত হলে","delivered" to "ডেলিভারি সম্পন্ন হলে","customer_payment_collected" to "কাস্টমারের পেমেন্ট সংগ্রহ হলে"))
 private val days=field("অতিরিক্ত অপেক্ষার দিন");private val feedback=TextView(context)
 private val priceStatus=TextView(context);private val deliveryStatus=TextView(context);private val payoutStatus=TextView(context)
 private val savePrice=button("Pricing সংরক্ষণ");private val saveDelivery=button("Delivery সংরক্ষণ");private val savePayout=button("Payout সংরক্ষণ")
 init{setBackgroundColor(Color.rgb(246,248,251));isFillViewport=true;addView(root)
  root.addView(label("Reseller Business Settings",23f,INK,true))
  root.addView(label("শুধু Reseller মডেলের নীতি। Own ও Supplier-এর কোড বা ডেটা এখানে ব্যবহার করা হয় না।",13f,MUTED))
  root.addView(button("রিফ্রেশ").apply{setOnClickListener{actions.reload()}})
  root.addView(feedback)
  root.addView(card{addView(label("01  Pricing & Markup",18f,INK,true));addView(label("মার্কআপ সীমা, প্রয়োগক্ষেত্র ও ডিফল্ট হার নির্ধারণ করুন।",12f,MUTED));addView(priceStatus);addView(min);addView(max);addView(markup);addView(priceScope);addView(savePrice)})
  savePrice.setOnClickListener{actions.pricing(min.text.toString(),max.text.toString(),priceScope.value(),markup.text.toString())}
  root.addView(card{addView(label("02  Delivery Charge",18f,INK,true));addView(label("রিসেলার ডেলিভারি চার্জ বহন করে।",12f,MUTED));addView(deliveryStatus);addView(deliveryScope);addView(delivery);addView(saveDelivery)})
  saveDelivery.setOnClickListener{actions.delivery(deliveryScope.value(),delivery.text.toString())}
  root.addView(card{addView(label("03  Payout Eligibility",18f,INK,true));addView(label("পেআউটের যোগ্যতার ঘটনা ও অপেক্ষার সময় নির্ধারণ করুন।",12f,MUTED));addView(payoutStatus);addView(payoutEvent);addView(days);addView(savePayout)})
  savePayout.setOnClickListener{actions.payout(payoutEvent.value(),days.text.toString())}
 }
 fun render(s:ResellerPolicyState){
  feedback.text=s.error?:s.message.orEmpty();feedback.setTextColor(if(s.error!=null)Color.rgb(185,28,28)else Color.rgb(21,128,61))
  priceStatus.text=if(s.settings.pricingConfigured)"Configured" else "Not configured • Pricing actions remain blocked"
  deliveryStatus.text=if(s.settings.deliveryConfigured)"Configured" else "Not configured • Delivery actions remain blocked"
  payoutStatus.text=if(s.settings.payoutConfigured)"Configured" else "Not configured • Payout actions remain blocked"
  if(s.loading)feedback.text="Reseller settings লোড হচ্ছে…"
  if(s.saving!=null)feedback.text="${s.saving} policy সংরক্ষণ হচ্ছে…"
  val p=s.settings
  put(min,p.minMarkup?.toPlainString());put(max,p.maxMarkup?.toPlainString());put(markup,p.defaultMarkup?.toPlainString())
  put(delivery,p.defaultDelivery?.toPlainString());put(days,p.payoutWaitingDays?.toString())
  select(priceScope,p.markupScope);select(deliveryScope,p.deliveryScope);select(payoutEvent,p.payoutEvent)
  listOf(savePrice,saveDelivery,savePayout).forEach{it.isEnabled=!s.loading&&s.saving==null}
 }
 private fun put(f:EditText,v:String?){if(!f.hasFocus()&&v!=null&&f.text.toString()!=v)f.setText(v)}
 private fun select(sp:Spinner,v:String?){if(v==null)return;val a=sp.adapter as Values;val i=a.items.indexOfFirst{it.first==v};if(i>=0&&sp.selectedItemPosition!=i)sp.setSelection(i)}
 private fun Spinner.value()=(selectedItem as? Pair<*,*>)?.first as? String? ?: ""
 private fun spinner(items:List<Pair<String,String>>)=Spinner(context).apply{adapter=Values(context,items)}
 private class Values(c:Context,val items:List<Pair<String,String>>):ArrayAdapter<Pair<String,String>>(c,android.R.layout.simple_spinner_item,items){
  init{setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)}
  override fun getView(p:Int,v:View?,parent:android.view.ViewGroup)=super.getView(p,v,parent).apply{text=items[p].second}
  override fun getDropDownView(p:Int,v:View?,parent:android.view.ViewGroup)=super.getDropDownView(p,v,parent).apply{text=items[p].second}
 }
 private fun field(h:String)=EditText(context).apply{hint=h;inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL;setTextColor(INK);background=rounded(Color.WHITE);setPadding(dp(12),dp(10),dp(12),dp(10))}
 private fun button(t:String)=Button(context).apply{text=t;isAllCaps=false}
 private fun card(block:LinearLayout.()->Unit)=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;background=rounded(Color.WHITE);setPadding(dp(14),dp(14),dp(14),dp(14));block();layoutParams=LayoutParams(-1,-2).apply{bottomMargin=dp(12)}}
 private fun label(t:String,size:Float,color:Int,bold:Boolean=false)=TextView(context).apply{text=t;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD);setPadding(0,dp(4),0,dp(6))}
 private fun rounded(c:Int)=GradientDrawable().apply{setColor(c);cornerRadius=dp(12).toFloat();setStroke(dp(1),Color.rgb(226,232,240))}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private companion object{val INK=Color.rgb(15,23,42);val MUTED=Color.rgb(71,85,105)}
}
