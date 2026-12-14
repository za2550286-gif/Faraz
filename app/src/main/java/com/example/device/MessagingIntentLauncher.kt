package com.example.device

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

private const val TAG = "MessagingLauncher"

object MessagingIntentLauncher {

    fun openSmsComposer(context: Context, recipient: String, body: String): Boolean {
        val cleanedRecipient = recipient.trim()
        val uri = if (cleanedRecipient.isNotEmpty()) {
            Uri.parse("smsto:${Uri.encode(cleanedRecipient)}")
        } else {
            Uri.parse("smsto:")
        }
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                openShareSheet(context, body)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open SMS composer", e)
            openShareSheet(context, body)
        }
    }

    fun isWhatsAppInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.whatsapp", PackageManager.GET_ACTIVITIES)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openWhatsAppOrShare(context: Context, body: String): Boolean {
        if (isWhatsAppInstalled(context)) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(intent)
                true
            } catch (e: Exception) {
                Log.w(TAG, "WhatsApp launch failed, falling back to Share Sheet", e)
                openShareSheet(context, body)
            }
        }
        return openShareSheet(context, body)
    }

    fun openShareSheet(context: Context, body: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, "Send Message").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch Share Sheet", e)
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
