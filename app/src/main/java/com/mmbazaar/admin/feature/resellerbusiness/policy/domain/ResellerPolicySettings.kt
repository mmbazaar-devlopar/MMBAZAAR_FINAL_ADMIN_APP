package com.mmbazaar.admin.feature.resellerbusiness.policy.domain

import java.math.BigDecimal

data class ResellerPolicySettings(
 val minMarkup: BigDecimal?=null, val maxMarkup: BigDecimal?=null,
 val markupScope: String?=null, val defaultMarkup: BigDecimal?=null,
 val deliveryScope: String?=null, val defaultDelivery: BigDecimal?=null,
 val payoutEvent: String?=null, val payoutWaitingDays: Int?=null,
 val pricingConfigured:Boolean=false, val deliveryConfigured:Boolean=false, val payoutConfigured:Boolean=false
)

object ResellerPolicyValidator {
 fun pricing(min:String,max:String,scope:String,value:String) {
  val a=min.toBigDecimalOrNull()?:error("সর্বনিম্ন মার্কআপ শতাংশ সঠিকভাবে লিখুন।")
  val b=max.toBigDecimalOrNull()?:error("সর্বোচ্চ মার্কআপ শতাংশ সঠিকভাবে লিখুন।")
  val c=value.toBigDecimalOrNull()?:error("ডিফল্ট মার্কআপ শতাংশ সঠিকভাবে লিখুন।")
  require(a>=BigDecimal.ZERO && b>=a && c>=a && c<=b){"মার্কআপের হার অনুমোদিত সীমার মধ্যে হতে হবে।"}
  require(scope in setOf("global","per_reseller","per_product","per_reseller_product")){"মার্কআপ প্রয়োগক্ষেত্র নির্বাচন করুন।"}
 }
 fun delivery(scope:String,amount:String) {
  val n=amount.toBigDecimalOrNull()?:error("ডেলিভারি চার্জ সঠিকভাবে লিখুন।")
  require(n>=BigDecimal.ZERO && scope in setOf("per_product","per_order")){"ডেলিভারি চার্জের তথ্য সঠিক নয়।"}
 }
 fun payout(event:String,days:String) {
  val n=days.toIntOrNull()?:error("অপেক্ষার দিন সংখ্যা সঠিকভাবে লিখুন।")
  require(event in setOf("order_confirmed","delivered","customer_payment_collected") && n in 0..365){"পেআউট যোগ্যতার তথ্য সঠিক নয়।"}
 }
}
