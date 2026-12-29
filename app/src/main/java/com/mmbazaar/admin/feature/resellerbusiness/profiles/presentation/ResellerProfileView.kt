package com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation
import android.content.Context
import android.graphics.Color
import android.widget.*
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.*
class ResellerProfileView(context:Context,private val actions:Actions):ScrollView(context){
 interface Actions{fun reload();fun save(id:String,name:String,phone:String,whatsapp:String,email:String,address:String,status:String,notes:String);fun changeStatus(profile:ResellerProfile,status:String)}
 private val body=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(24))}
 private val statusText=TextView(context).apply{textSize=13f}
 private val fields=mutableListOf<EditText>();private val status=Spinner(context);private var selectedId=""
 private val list=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL}
 private val statusKeys=listOf("pending","approved","active","suspended","rejected")
 init{setFillViewport(true);addView(body);body.addView(TextView(context).apply{text="রিসেলার প্রোফাইল ও অনুমোদন";textSize=21f;setTextColor(Color.rgb(15,23,42));setTypeface(typeface,1)});body.addView(statusText)
  listOf("রিসেলারের নাম","ফোন নম্বর","WhatsApp নম্বর","ইমেইল","ঠিকানা","Admin Note").forEach{hint->body.addView(TextView(context).apply{text=hint;textSize=13f;setTextColor(Color.rgb(71,85,105))});fields+=EditText(context).apply{this.hint=hint;if(hint=="ঠিকানা"||hint=="Admin Note")minLines=2};body.addView(fields.last())}
  status.adapter=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,listOf("Pending","Approved","Active","Suspended","Rejected"))
  body.addView(TextView(context).apply{text="Approval Status";textSize=13f;setTextColor(Color.rgb(71,85,105))});body.addView(status)
  body.addView(Button(context).apply{text="প্রোফাইল সংরক্ষণ";isAllCaps=false;setOnClickListener{val v=fields.map{it.text.toString()};actions.save(selectedId,v[0],v[1],v[2],v[3],v[4],statusKeys[status.selectedItemPosition],v[5]);clearForm()}})
  body.addView(Button(context).apply{text="নতুন রিসেলার / ফর্ম পরিষ্কার";isAllCaps=false;setOnClickListener{clearForm()}})
  body.addView(Button(context).apply{text="রিফ্রেশ";isAllCaps=false;setOnClickListener{actions.reload()}})
  body.addView(TextView(context).apply{text="রিসেলার তালিকা · সম্পাদনার জন্য কার্ডে চাপ দিন";textSize=18f;setTextColor(Color.BLACK)});body.addView(list)
 }
 fun render(s:ResellerProfilesState){statusText.text=when{s.loading->"লোড হচ্ছে…";s.saving->"সংরক্ষণ হচ্ছে…";s.error!=null->s.error;else->s.message.orEmpty()};list.removeAllViews()
  s.profiles.forEach{p->val card=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(10),dp(10),dp(10),dp(10));setBackgroundColor(Color.WHITE);setOnClickListener{edit(p)}}
   card.addView(TextView(context).apply{text="${p.displayName}\n${p.phone} · ${p.whatsapp}\n${p.email}\n${p.address}\nStatus: ${p.status}";textSize=14f;setTextColor(Color.rgb(30,41,59))})
   val row=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL}
   listOf("approved" to "Approve","active" to "Activate","suspended" to "Suspend","rejected" to "Reject").forEach{(key,label)->row.addView(Button(context).apply{text=label;isAllCaps=false;setOnClickListener{actions.changeStatus(p,key)}})}
   card.addView(row);list.addView(card,LayoutParams(-1,LayoutParams.WRAP_CONTENT).apply{bottomMargin=dp(8)})
  }
 }
 private fun edit(p:ResellerProfile){selectedId=p.id;listOf(p.displayName,p.phone,p.whatsapp,p.email,p.address,p.adminNotes).forEachIndexed{i,v->fields[i].setText(v)};status.setSelection(statusKeys.indexOf(p.status).coerceAtLeast(0));statusText.text="Editing: ${p.displayName}"}
 private fun clearForm(){selectedId="";fields.forEach{it.text.clear()};status.setSelection(0)}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}
