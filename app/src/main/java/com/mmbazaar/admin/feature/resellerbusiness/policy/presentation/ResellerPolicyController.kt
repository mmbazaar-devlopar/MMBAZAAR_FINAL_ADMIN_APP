package com.mmbazaar.admin.feature.resellerbusiness.policy.presentation

import com.mmbazaar.admin.feature.resellerbusiness.policy.data.SupabaseResellerPolicyRepository
import com.mmbazaar.admin.feature.resellerbusiness.policy.domain.ResellerPolicySettings
import com.mmbazaar.admin.feature.resellerbusiness.policy.domain.ResellerPolicyValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResellerPolicyState(val loading:Boolean=false,val saving:String?=null,
 val settings:ResellerPolicySettings=ResellerPolicySettings(),val error:String?=null,val message:String?=null)

class ResellerPolicyController(private val repo:SupabaseResellerPolicyRepository,private val scope:CoroutineScope){
 private val mutable=MutableStateFlow(ResellerPolicyState())
 val state:StateFlow<ResellerPolicyState> = mutable.asStateFlow()
 fun load(){if(mutable.value.loading)return;mutable.value=mutable.value.copy(loading=true,error=null,message=null)
  scope.launch{try{mutable.value=mutable.value.copy(loading=false,settings=repo.load())}
   catch(c:CancellationException){mutable.value=mutable.value.copy(loading=false);throw c}
   catch(e:Exception){mutable.value=mutable.value.copy(loading=false,error=e.message?: "Reseller settings লোড হয়নি।")}}}
 fun savePricing(min:String,max:String,scopeValue:String,value:String){
  try{ResellerPolicyValidator.pricing(min,max,scopeValue,value)}catch(e:IllegalArgumentException){mutable.value=mutable.value.copy(error=e.message);return}
  runSave("pricing"){repo.savePricing(min.toBigDecimal(),max.toBigDecimal(),scopeValue,value.toBigDecimal())}
 }
 fun saveDelivery(scopeValue:String,amount:String){
  try{ResellerPolicyValidator.delivery(scopeValue,amount)}catch(e:IllegalArgumentException){mutable.value=mutable.value.copy(error=e.message);return}
  runSave("delivery"){repo.saveDelivery(scopeValue,amount.toBigDecimal())}
 }
 fun savePayout(event:String,days:String){
  try{ResellerPolicyValidator.payout(event,days)}catch(e:IllegalArgumentException){mutable.value=mutable.value.copy(error=e.message);return}
  runSave("payout"){repo.savePayout(event,days.toInt())}
 }
 private fun runSave(section:String,op:suspend()->Unit){if(mutable.value.saving!=null)return
  mutable.value=mutable.value.copy(saving=section,error=null,message=null)
  scope.launch{try{op();val fresh=repo.load();mutable.value=mutable.value.copy(saving=null,settings=fresh,message="$section policy সংরক্ষিত হয়েছে।")}
   catch(c:CancellationException){mutable.value=mutable.value.copy(saving=null);throw c}
   catch(e:Exception){mutable.value=mutable.value.copy(saving=null,error=e.message?: "নীতিমালা সংরক্ষণ হয়নি।")}}}
}
