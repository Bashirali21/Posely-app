package com.posely.data.monetization.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module

/** Koin module for :data:monetization. CurrentActivityProvider is bound by the app. */
@Module
@ComponentScan("com.posely.data.monetization")
class MonetizationDataModule
