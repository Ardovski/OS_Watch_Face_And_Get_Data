package com.ardovski.watchface

import android.graphics.RectF
import android.view.SurfaceHolder
import androidx.wear.watchface.ComplicationSlot
import androidx.wear.watchface.ComplicationSlotsManager
import androidx.wear.watchface.CanvasComplicationFactory
import androidx.wear.watchface.WatchFace
import androidx.wear.watchface.WatchFaceService
import androidx.wear.watchface.WatchFaceType
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.complications.ComplicationSlotBounds
import androidx.wear.watchface.complications.DefaultComplicationDataSourcePolicy
import androidx.wear.watchface.complications.SystemDataSources
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.rendering.CanvasComplicationDrawable
import androidx.wear.watchface.complications.rendering.ComplicationDrawable
import androidx.wear.watchface.style.CurrentUserStyleRepository
import androidx.wear.watchface.style.UserStyleSchema
import androidx.wear.watchface.style.UserStyleSetting
import androidx.wear.watchface.style.UserStyleSetting.ListUserStyleSetting
import androidx.wear.watchface.style.WatchFaceLayer

class MyWatchFaceService : WatchFaceService() {

    // Complication IDs
    companion object {
        const val LEFT_COMPLICATION_ID = 100
        const val RIGHT_COMPLICATION_ID = 101
        
        const val COLOR_STYLE_ID = "color_style_setting"
        const val LAYOUT_STYLE_ID = "layout_style_setting"
    }

    override fun createUserStyleSchema(): UserStyleSchema {
        // 1. Layout Style: Dashboard (Default) vs Custom
        val layoutStyle = ListUserStyleSetting(
            UserStyleSetting.Id(LAYOUT_STYLE_ID),
            resources,
            R.string.style_layout_title,
            R.string.style_layout_desc,
            null,
            listOf(
                ListUserStyleSetting.ListOption(
                    UserStyleSetting.Option.Id("dashboard"),
                    resources,
                    R.string.style_layout_dashboard,
                    null
                ),
                ListUserStyleSetting.ListOption(
                    UserStyleSetting.Option.Id("custom"),
                    resources,
                    R.string.style_layout_custom,
                    null
                )
            ),
            listOf(WatchFaceLayer.BASE)
        )

        // 2. Color Style
        val colorStyle = ListUserStyleSetting(
            UserStyleSetting.Id(COLOR_STYLE_ID),
            resources,
            R.string.style_color_title,
            R.string.style_color_desc,
            null,
            listOf(
                ListUserStyleSetting.ListOption(UserStyleSetting.Option.Id("cyan"), resources, R.string.color_cyan, null),
                ListUserStyleSetting.ListOption(UserStyleSetting.Option.Id("green"), resources, R.string.color_green, null),
                ListUserStyleSetting.ListOption(UserStyleSetting.Option.Id("red"), resources, R.string.color_red, null),
                ListUserStyleSetting.ListOption(UserStyleSetting.Option.Id("gold"), resources, R.string.color_gold, null)
            ),
            listOf(WatchFaceLayer.BASE)
        )

        return UserStyleSchema(listOf(layoutStyle, colorStyle))
    }

    override fun createComplicationSlotsManager(
        currentUserStyleRepository: CurrentUserStyleRepository
    ): ComplicationSlotsManager {
        val leftSlot = ComplicationSlot.createRoundRectComplicationSlotBuilder(
            id = LEFT_COMPLICATION_ID,
            canvasComplicationFactory = CanvasComplicationFactory { watchState, listener ->
                CanvasComplicationDrawable(
                    ComplicationDrawable(this),
                    watchState,
                    listener
                )
            },
            supportedTypes = listOf(
                ComplicationType.SHORT_TEXT,
                ComplicationType.SMALL_IMAGE,
                ComplicationType.RANGED_VALUE
            ),
            defaultDataSourcePolicy = DefaultComplicationDataSourcePolicy(
                SystemDataSources.DATA_SOURCE_WATCH_BATTERY
            ),
            bounds = ComplicationSlotBounds(RectF(0.2f, 0.6f, 0.4f, 0.8f)) 
        ).build()

        val rightSlot = ComplicationSlot.createRoundRectComplicationSlotBuilder(
            id = RIGHT_COMPLICATION_ID,
            canvasComplicationFactory = CanvasComplicationFactory { watchState, listener ->
                CanvasComplicationDrawable(
                    ComplicationDrawable(this),
                    watchState,
                    listener
                )
            },
            supportedTypes = listOf(
                ComplicationType.SHORT_TEXT,
                ComplicationType.SMALL_IMAGE,
                ComplicationType.RANGED_VALUE
            ),
            defaultDataSourcePolicy = DefaultComplicationDataSourcePolicy(
                SystemDataSources.DATA_SOURCE_STEP_COUNT
            ),
            bounds = ComplicationSlotBounds(RectF(0.6f, 0.6f, 0.8f, 0.8f))
        ).build()

        return ComplicationSlotsManager(
            listOf(leftSlot, rightSlot),
            currentUserStyleRepository
        )
    }

    override suspend fun createWatchFace(
        surfaceHolder: SurfaceHolder,
        watchState: WatchState,
        complicationSlotsManager: ComplicationSlotsManager,
        currentUserStyleRepository: CurrentUserStyleRepository
    ): WatchFace {
        val renderer = MyRenderer(
            context = applicationContext,
            surfaceHolder = surfaceHolder,
            watchState = watchState,
            complicationSlotsManager = complicationSlotsManager,
            userStyleRepo = currentUserStyleRepository,
            canvasComplicationDrawable = ComplicationDrawable(applicationContext) 
        )
        
        return WatchFace(
            watchFaceType = WatchFaceType.DIGITAL,
            renderer = renderer
        )
    }
}
