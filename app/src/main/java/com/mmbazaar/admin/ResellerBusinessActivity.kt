package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.feature.resellerbusiness.policy.presentation.ResellerPolicyController
import com.mmbazaar.admin.feature.resellerbusiness.policy.presentation.ResellerPolicyView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Reseller-only workspace. It receives no Own or Supplier business repository. */
class ResellerBusinessActivity:Activity(){
 private val app get()=application as AdminApplication
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
 private var view:ResellerPolicyView?=null
 private val controller by lazy{ResellerPolicyController(requireNotNull(app.resellerPolicyRepository),scope)}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val principal=(app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
  if(principal !is AdminPrincipal.AdminAccount||!AdminAccessPolicy.allows(principal,AdminAction.MANAGE_SETTINGS)){finish();return}
  window.statusBarColor=Color.rgb(15,23,42);window.navigationBarColor=Color.rgb(15,23,42)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(246,248,251))}
  val header=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(8));setBackgroundColor(Color.WHITE)}
  header.addView(TextView(this).apply{text="MM BAZAAR / RESELLER BUSINESS";textSize=12f;setTextColor(Color.rgb(71,85,105))})
  header.addView(TextView(this).apply{text="রিসেলার ব্যবসা ব্যবস্থাপনা";textSize=23f;setTextColor(Color.rgb(15,23,42));setTypeface(typeface,android.graphics.Typeface.BOLD)})
  header.addView(Button(this).apply{text="সেক্টর নির্বাচন";isAllCaps=false;setOnClickListener{finish()}})
  view=ResellerPolicyView(this,object:ResellerPolicyView.Actions{
   override fun reload()=controller.load()
   override fun pricing(min:String,max:String,scope:String,value:String)=controller.savePricing(min,max,scope,value)
   override fun delivery(scope:String,amount:String)=controller.saveDelivery(scope,amount)
   override fun payout(event:String,days:String)=controller.savePayout(event,days)
  })
  root.addView(header);root.addView(view,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
  scope.launch{controller.state.collect{view?.render(it)}};controller.load()
 }
 override fun onDestroy(){scope.cancel();super.onDestroy()}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
}
