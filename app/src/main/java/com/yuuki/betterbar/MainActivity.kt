package com.yuuki.betterbar

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
import com.yuuki.betterbar.ui.screens.home.MainContent
import com.yuuki.betterbar.ui.theme.BetterBarTheme
import com.yuuki.betterbar.ui.theme.activated
import com.yuuki.betterbar.ui.theme.inactivated
import com.yuuki.betterbar.utils.isXposedPrefsAvailable
import java.io.DataOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BetterBarTheme {

                if(isModuleActive()){
                    MainContent(
                        true,
                        Color.Black,
                        refreshSystemui = {
                            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                            refreshUI()
                        },
                        rebootDevice = {
                            rebootPhone()
                        },
                        onConfirmClick = {
                            joinQQGroup("ScaxpD6_dYtj3zdHtSQTR_n6i1SZACx1")
                        }
                    )
                }

                else{
                    MainContent(
                        false,
                        Color.Black,
                        refreshSystemui = {
                            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                            refreshUI()
                        },
                        rebootDevice = {
                            rebootPhone()
                        },
                        onConfirmClick = {
                            joinQQGroup("ScaxpD6_dYtj3zdHtSQTR_n6i1SZACx1")
                        }
                    )
                }

            }
        }
    }

    fun joinQQGroup(key: String): Boolean {
        val intent = Intent()
        intent.setData(Uri.parse("mqqopensdkapi://bizAgent/qm/qr?url=http%3A%2F%2Fqm.qq.com%2Fcgi-bin%2Fqm%2Fqr%3Ffrom%3Dapp%26p%3Dandroid%26jump_from%3Dwebapi%26k%3D$key"))
        // 此Flag可根据具体产品需要自定义，如设置，则在加群界面按返回，返回手Q主界面，不设置，按返回会返回到呼起产品界面    //intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
            return true
        } catch (e: Exception) {
            // 未安装手Q或安装的版本不支持
            return false
        }
    }

    fun refreshUI() {
        Toast.makeText(this, getString(R.string.toast_restarting_systemui), Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val cmd = "killall com.android.systemui || pkill -x com.android.systemui || pkill -f com.android.systemui"
                val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                val code = proc.waitFor()
                if (code != 0) {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            getString(R.string.toast_systemui_failed, code),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (t: Throwable) {
                runOnUiThread {
                    Toast.makeText(this, getString(R.string.toast_no_root, t.message ?: ""), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    fun rebootPhone() {
        Toast.makeText(this, getString(R.string.toast_restarting_device), Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", "reboot"))
                val code = proc.waitFor()
                if (code != 0) {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            getString(R.string.toast_device_failed, code),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (t: Throwable) {
                runOnUiThread {
                    Toast.makeText(this, getString(R.string.toast_no_root, t.message ?: ""), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    fun isModuleActive(): Boolean {
        // LSPosed/Vector solo permite MODE_WORLD_READABLE cuando el modulo esta habilitado.
        return isXposedPrefsAvailable(this)
    }

}