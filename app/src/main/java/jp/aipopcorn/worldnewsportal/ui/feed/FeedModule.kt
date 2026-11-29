package jp.aipopcorn.worldnewsportal.ui.feed

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val feedModule = module {
    viewModel { NewsFeedViewModel(newsRepository = get()) }
}
