package com.example.lifexp.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.lifexp.LifeXPApplication
import com.example.lifexp.ui.viewmodel.CalendarViewModel
import com.example.lifexp.ui.viewmodel.BadgeViewModel
import com.example.lifexp.ui.viewmodel.FocusViewModel
import com.example.lifexp.ui.viewmodel.HabitsViewModel
import com.example.lifexp.ui.viewmodel.HomeViewModel
import com.example.lifexp.ui.viewmodel.InsightsViewModel
import com.example.lifexp.ui.viewmodel.JournalViewModel
import com.example.lifexp.ui.viewmodel.ProfileViewModel
import com.example.lifexp.ui.viewmodel.TasksViewModel

/** One factory for every ViewModel; add new initializers here as screens get built. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { TasksViewModel(lifeXPApp().repository) }
        initializer {
            BadgeViewModel(
                lifeXPApp().repository,
                lifeXPApp().habitRepository,
                lifeXPApp().journalRepository,
                lifeXPApp().focusRepository,
                lifeXPApp().settingsRepository
            )
        }
        initializer { HomeViewModel(lifeXPApp().repository, lifeXPApp().settingsRepository) }
        initializer { CalendarViewModel(lifeXPApp().repository) }
        initializer { HabitsViewModel(lifeXPApp().habitRepository) }
        initializer { JournalViewModel(lifeXPApp().journalRepository, lifeXPApp().repository, lifeXPApp()) }
        initializer { FocusViewModel(lifeXPApp().focusRepository, lifeXPApp().reminderScheduler) }
        initializer {
            ProfileViewModel(
                lifeXPApp().repository,
                lifeXPApp().habitRepository,
                lifeXPApp().journalRepository,
                lifeXPApp().focusRepository,
                lifeXPApp().settingsRepository,
                lifeXPApp().reminderScheduler
            )
        }
        initializer {
            InsightsViewModel(
                lifeXPApp().repository,
                lifeXPApp().habitRepository,
                lifeXPApp().journalRepository,
                lifeXPApp().focusRepository
            )
        }
    }
}

private fun CreationExtras.lifeXPApp(): LifeXPApplication =
    this[AndroidViewModelFactory.APPLICATION_KEY] as LifeXPApplication
