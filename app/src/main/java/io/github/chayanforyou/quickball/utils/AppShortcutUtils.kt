package io.github.chayanforyou.quickball.utils

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Parcelable
import android.util.Base64
import android.util.Log
import android.util.Xml
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import io.github.chayanforyou.quickball.domain.models.AppShortcut
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.domain.models.ShortcutApp
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream

private const val TAG = "AppShortcutUtils"
private const val ICON_SIZE_PX = 144
private const val SHORTCUTS_META_DATA = "android.app.shortcuts"
private const val ACTION_CALL_PRIVILEGED = "android.intent.action.CALL_PRIVILEGED"

private const val URI_GRANT_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
        Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

// Must stay sorted by value
@SuppressLint("InlinedApi")
private val SHORTCUT_ATTRS = intArrayOf(
    android.R.attr.icon,
    android.R.attr.enabled,
    android.R.attr.shortcutShortLabel,
    android.R.attr.shortcutLongLabel
)
private const val ATTR_ICON = 0
private const val ATTR_ENABLED = 1
private const val ATTR_SHORT_LABEL = 2
private const val ATTR_LONG_LABEL = 3

fun Context.loadShortcutApps(): List<ShortcutApp> {
    val launchers = queryActivities(
        intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
        flags = PackageManager.GET_META_DATA
    )
    val creators = queryActivities(Intent(Intent.ACTION_CREATE_SHORTCUT)).filter { canStart(it) }

    val shortcuts = launchers.map { it.packageName to readDeclaredShortcuts(it) } +
            creators.map { it.packageName to listOf(createShortcutCreator(it)) }

    return shortcuts
        .groupBy({ it.first }, { it.second })
        .filterKeys { it != packageName }
        .mapValues { (_, lists) -> lists.flatten().distinctBy { it.intentUri ?: it.creator } }
        .filterValues { it.isNotEmpty() }
        .map { (packageName, shortcuts) -> createShortcutApp(packageName, shortcuts) }
        .sortedBy { it.appName.lowercase() }
}

fun Context.readCreatedShortcut(packageName: String, result: Intent): QuickBallMenuItem? {
    @Suppress("DEPRECATION")
    val intentUri = result.getParcelable<Intent>(Intent.EXTRA_SHORTCUT_INTENT)
        ?.toUri(Intent.URI_INTENT_SCHEME)
        ?.takeIf { resolveShortcutIntent(it) != null }
        ?: return null

    @Suppress("DEPRECATION")
    val title = result.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)

    return QuickBallMenuItem.createAppMenuItem(
        appName = if (title.isNullOrBlank()) getAppName(packageName) else title,
        packageName = packageName,
        shortcutIntent = intentUri,
        shortcutIcon = readCreatedIcon(result)?.encodeIcon()
    )
}

// The uri may come from a backup file, so it must not open more than the user could
fun Context.resolveShortcutIntent(intentUri: String): Intent? {
    val intent = runCatching { Intent.parseUri(intentUri, Intent.URI_INTENT_SCHEME) }.getOrNull() ?: return null
    intent.selector = null
    intent.flags = intent.flags and URI_GRANT_FLAGS.inv()
    if (intent.action == Intent.ACTION_CALL || intent.action == ACTION_CALL_PRIVILEGED) {
        intent.openDialerInstead()
    }

    val target = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
    return intent.takeIf { target != null && target.packageName != packageName && canStart(target) }
}

fun Drawable.encodeIcon(): String {
    val output = ByteArrayOutputStream()
    toBitmap(ICON_SIZE_PX, ICON_SIZE_PX).compress(Bitmap.CompressFormat.PNG, 100, output)
    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}

fun Context.decodeIcon(icon: String): Drawable? = runCatching {
    val bytes = Base64.decode(icon, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.toDrawable(resources)
}.getOrNull()

private fun Context.createShortcutApp(packageName: String, shortcuts: List<AppShortcut>) = ShortcutApp(
    packageName = packageName,
    appName = getAppName(packageName),
    icon = packageManager.getApplicationIcon(packageName),
    shortcuts = shortcuts
)

private fun Context.createShortcutCreator(activity: ActivityInfo) = AppShortcut(
    title = activity.loadLabel(packageManager).toString(),
    icon = activity.loadIcon(packageManager),
    creator = ComponentName(activity.packageName, activity.name)
)

private fun Context.readDeclaredShortcuts(activity: ActivityInfo): List<AppShortcut> {
    val shortcuts = mutableListOf<AppShortcut>()
    try {
        val resources = packageManager.getResourcesForApplication(activity.applicationInfo)
        activity.loadXmlMetaData(packageManager, SHORTCUTS_META_DATA)?.use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.isStartOf("shortcut")) {
                    readDeclaredShortcut(resources, parser)?.let { shortcuts.add(it) }
                }
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to read shortcuts of ${activity.packageName}", e)
    }
    return shortcuts
}

private fun Context.readDeclaredShortcut(resources: Resources, parser: XmlPullParser): AppShortcut? {
    val values = resources.obtainAttributes(Xml.asAttributeSet(parser), SHORTCUT_ATTRS)
    val isEnabled = values.getBoolean(ATTR_ENABLED, true)
    val iconRes = values.getResourceId(ATTR_ICON, 0)
    val title = values.getString(ATTR_SHORT_LABEL) ?: values.getString(ATTR_LONG_LABEL)
    values.recycle()

    val intentUri = readLastIntent(resources, parser)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ?.toUri(Intent.URI_INTENT_SCHEME)

    if (!isEnabled || title.isNullOrBlank() || intentUri == null) return null
    if (resolveShortcutIntent(intentUri) == null) return null
    return AppShortcut(title, resources.loadDrawable(iconRes), intentUri)
}

// The intents before the last one only fill the back stack
private fun readLastIntent(resources: Resources, parser: XmlPullParser): Intent? {
    var intent: Intent? = null
    val depth = parser.depth
    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType == XmlPullParser.END_TAG && parser.depth == depth) break
        if (parser.isStartOf("intent")) {
            intent = Intent.parseIntent(resources, parser, Xml.asAttributeSet(parser))
        }
    }
    return intent
}

@Suppress("DEPRECATION")
private fun Context.readCreatedIcon(result: Intent): Drawable? {
    val bitmap = result.getParcelable<Bitmap>(Intent.EXTRA_SHORTCUT_ICON)
    if (bitmap != null) return bitmap.toDrawable(resources)

    val icon = result.getParcelable<Intent.ShortcutIconResource>(Intent.EXTRA_SHORTCUT_ICON_RESOURCE) ?: return null
    return runCatching {
        val appResources = packageManager.getResourcesForApplication(icon.packageName)
        appResources.loadDrawable(appResources.getIdentifier(icon.resourceName, null, null))
    }.getOrNull()
}

private fun Context.queryActivities(intent: Intent, flags: Int = 0): List<ActivityInfo> =
    packageManager.queryIntentActivities(intent, flags).map { it.activityInfo }

private fun Context.canStart(activity: ActivityInfo): Boolean {
    val permission = activity.permission
    return activity.exported && (permission.isNullOrEmpty() ||
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED)
}

private fun Context.getAppName(packageName: String): String =
    packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()

private fun Intent.openDialerInstead() {
    action = Intent.ACTION_DIAL
    component = null
    `package` = null
}

private inline fun <reified T : Parcelable> Intent.getParcelable(name: String): T? =
    IntentCompat.getParcelableExtra(this, name, T::class.java)

private fun Resources.loadDrawable(id: Int): Drawable? =
    runCatching { ResourcesCompat.getDrawable(this, id, null) }.getOrNull()

private fun XmlPullParser.isStartOf(tag: String) = eventType == XmlPullParser.START_TAG && name == tag
