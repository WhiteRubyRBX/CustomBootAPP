package com.whiteruby.customboot.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import rikka.shizuku.Shizuku

internal class ThemeInstallerClient(context: Context) {
    private val args = Shizuku.UserServiceArgs(
        ComponentName(context.applicationContext, ThemeFileService::class.java)
    ).daemon(false).processNameSuffix("theme-installer").version(3)
    private var service: IThemeFileService? = null
    private var connection: ServiceConnection? = null

    fun bind(onConnected: () -> Unit, onDisconnected: () -> Unit) {
        if (service != null) {
            onConnected()
            return
        }
        if (connection != null) return
        val next = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = IThemeFileService.Stub.asInterface(binder)
                onConnected()
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
                connection = null
                onDisconnected()
            }
        }
        connection = next
        try {
            Shizuku.bindUserService(args, next)
        } catch (error: Throwable) {
            connection = null
            throw error
        }
    }

    fun listBootAnimations(): List<String> =
        checkNotNull(service) { "Serviço privilegiado ainda não conectado." }.listBootAnimations()

    fun getBootAnimationDiagnostics(): String =
        checkNotNull(service) { "Serviço privilegiado ainda não conectado." }.getBootAnimationDiagnostics()

    fun replaceBootAnimation(name: String, sourcePath: String, createBackup: Boolean): String =
        checkNotNull(service) { "Serviço privilegiado ainda não conectado." }
            .replaceBootAnimation(name, sourcePath, createBackup)

    fun unbind() {
        runCatching { Shizuku.unbindUserService(args, connection, true) }
        connection = null
        service = null
    }
}