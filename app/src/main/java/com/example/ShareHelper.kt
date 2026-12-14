package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object ShareChallengeHelper {
    const val MEDIAFIRE_DOWNLOAD_URL = "https://www.mediafire.com/folder/6iim40zg37b5l/perme+darija"
    const val COPIED_TOAST_TEXT = "تم نسخ رسالة التحدي!"

    fun buildResultShareMessage(
        score: Int,
        politeness: Int,
        passed: Boolean = score >= 32,
        badge: FunnyBadgeId? = null
    ): String {
        val badgePhrase = if (badge != null) "حصلت على لقب [${badge.displayWithIcon}] " else ""
        return if (passed && score >= 32) {
            if (badge != null) {
                "🚨 عاجل: ${badgePhrase}وشديت البيرمي في لعبة البيرمي المغربي المضحك بنقطة $score/40 والأدب $politeness%! المونيتور بقى حال فمو 😎🚗. واش تقدر تغلبني ولا غادي تدخل فمول الكروسة؟ حملها دابا فابور من ميديا فاير: $MEDIAFIRE_DOWNLOAD_URL"
            } else {
                "🚨 عاجل: شديت البيرمي في لعبة البيرمي المغربي المضحك بنقطة $score/40 والأدب $politeness%! المونيتور بقى حال فمو 😎🚗. واش تقدر تغلبني ولا غادي تدخل فمول الكروسة؟ حملها دابا فابور من ميديا فاير: $MEDIAFIRE_DOWNLOAD_URL"
            }
        } else {
            if (badge != null) {
                "😭 كارثة فالصوغان! ${badgePhrase}وسقطت في البيرمي بنقطة $score/40 وقلبت الكروسة ديال مول الدلاح 🍉💥. المونيتور جرا عليا من الطوموبيل! جرب واش تقدر تسلك راسك حسن مني: $MEDIAFIRE_DOWNLOAD_URL"
            } else {
                "😭 كارثة فالصوغان! سقطت في البيرمي بنقطة $score/40 وقلبت الكروسة ديال مول الدلاح 🍉💥. المونيتور جرا عليا من الطوموبيل! جرب واش تقدر تسلك راسك حسن مني: $MEDIAFIRE_DOWNLOAD_URL"
            }
        }
    }

    fun buildHomeShareMessage(latestRecord: SeriesRecord? = null): String {
        if (latestRecord != null) {
            return buildResultShareMessage(
                score = latestRecord.score,
                politeness = latestRecord.politeness,
                passed = latestRecord.passed,
                badge = FunnyBadgeId.fromId(latestRecord.badgeId)
            )
        }
        return "🚗🔥 تحدّى صحابك في لعبة البيرمي المغربي المضحك (1000 موقف عملي بالدارجة)! واش تقدر تنجح مع المونيتور ومول الكروسة بلا ما تجمع 9 مخالفات؟ حملها دابا فابور من ميديا فاير: $MEDIAFIRE_DOWNLOAD_URL"
    }

    fun buildWhatsAppShareUrl(message: String): String {
        return "https://wa.me/?text=${Uri.encode(message)}"
    }

    fun buildNativeShareIntent(message: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تحدي البيرمي المغربي المضحك")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        return Intent.createChooser(sendIntent, "مشاركة النتيجة وتحدي الأصدقاء")
    }

    fun shareChallenge(context: Context, message: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Permi Maroc Challenge", message))
        Toast.makeText(context, COPIED_TOAST_TEXT, Toast.LENGTH_SHORT).show()

        val needsNewTask = context !is Activity
        try {
            val chooser = buildNativeShareIntent(message).apply {
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            try {
                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildWhatsAppShareUrl(message))).apply {
                    if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(waIntent)
            } catch (_: Exception) {
                // Clipboard & Toast confirmation already succeeded
            }
        }
    }
}
