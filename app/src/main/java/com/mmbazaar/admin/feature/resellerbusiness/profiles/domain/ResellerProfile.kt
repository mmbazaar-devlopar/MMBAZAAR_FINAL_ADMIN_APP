package com.mmbazaar.admin.feature.resellerbusiness.profiles.domain
data class ResellerProfile(val id:String,val displayName:String,val phone:String,val whatsapp:String,val email:String,val address:String,val status:String,val adminNotes:String)
data class ResellerProfilesState(val loading:Boolean=false,val saving:Boolean=false,val profiles:List<ResellerProfile> = emptyList(),val error:String?=null,val message:String?=null)
