package com.nivi.app.di

import android.content.Context
import com.nivi.app.data.FinanceRepository
import com.nivi.app.data.MoneyStore
import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.remote.Supabase
import com.nivi.app.data.session.SessionStore
import com.nivi.app.work.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Builds each part once, on first use. Screens and workers reach everything through here. */
class AppContainer(private val context: Context) {
  val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  val localDatabase: AppDatabase by lazy { AppDatabase.getInstance(context) }
  val sessionStore by lazy { SessionStore(context) }
  val supabase by lazy { Supabase(sessionStore) }
  val money by lazy { MoneyStore(localDatabase, supabase, sessionStore, Notifier(context)) }
  val nav by lazy { com.nivi.app.data.NavStore(context) }
  val logos by lazy { com.nivi.app.data.LogoStore(context, supabase, sessionStore, com.nivi.app.ui.components.BANK_LOGOS) }
  val finance by lazy { FinanceRepository(localDatabase, supabase, sessionStore, scope, money) }
  val captures by lazy { com.nivi.app.capture.Captures(context, localDatabase, sessionStore, finance) }
}
