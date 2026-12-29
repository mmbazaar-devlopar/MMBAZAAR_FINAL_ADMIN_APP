package com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation
import com.mmbazaar.admin.feature.resellerbusiness.profiles.data.SupabaseResellerProfileRepository
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
class ResellerProfileController(private val repo:SupabaseResellerProfileRepository,private val scope:CoroutineScope){
 private val mutable=MutableStateFlow(ResellerProfilesState());val state:StateFlow<ResellerProfilesState> = mutable
 fun load(){scope.launch{mutable.value=mutable.value.copy(loading=true,error=null);runCatching{repo.load()}.onSuccess{mutable.value=mutable.value.copy(loading=false,profiles=it)}.onFailure{mutable.value=mutable.value.copy(loading=false,error=it.message?: "রিসেলার তালিকা লোড হয়নি।")}}}
 fun save(id:String,name:String,phone:String,whatsapp:String,email:String,address:String,status:String,notes:String){scope.launch{try{
  require(name.isNotBlank()&&phone.isNotBlank()){"রিসেলারের নাম ও ফোন দিতে হবে।"}
  require(status in setOf("pending","approved","active","suspended","rejected")){"Status সঠিক নয়।"}
  mutable.value=mutable.value.copy(saving=true,error=null,message=null)
  repo.save(ResellerProfile(id,name.trim(),phone.trim(),whatsapp.trim(),email.trim(),address.trim(),status,notes.trim()))
  mutable.value=mutable.value.copy(saving=false,message="রিসেলার প্রোফাইল সংরক্ষণ হয়েছে।");load()
 }catch(t:Throwable){mutable.value=mutable.value.copy(saving=false,error=t.message?: "সংরক্ষণ হয়নি।")}}}
 fun changeStatus(p:ResellerProfile,status:String)=save(p.id,p.displayName,p.phone,p.whatsapp,p.email,p.address,status,p.adminNotes)
}
