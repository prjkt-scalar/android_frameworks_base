/*
 * Copyright (C) 2026 Project Scalar
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.volume.dialog

import com.android.systemui.axion.volume.AxionVolumeDialogPlugin
import com.android.systemui.dagger.qualifiers.Application
import com.android.systemui.plugins.VolumeDialog
import com.android.systemui.volume.dialog.domain.interactor.VolumeStyleInteractor
import dagger.Lazy
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Adds the selected panel style to the stock dialog, which keeps showing the volume warnings. */
class StyledVolumeDialog
@Inject
constructor(
    @Application private val scope: CoroutineScope,
    private val stockDialog: VolumeDialogPlugin,
    private val styledDialog: Lazy<AxionVolumeDialogPlugin>,
    private val volumeStyleInteractor: VolumeStyleInteractor,
) : VolumeDialog {

    private var job: Job? = null
    private var isStyledDialogActive = false

    override fun init(windowType: Int, callback: VolumeDialog.Callback) {
        stockDialog.init(windowType, callback)
        job =
            scope.launch {
                volumeStyleInteractor.isStockStyle.collect { isStockStyle ->
                    if (isStockStyle) {
                        destroyStyledDialog()
                    } else if (!isStyledDialogActive) {
                        isStyledDialogActive = true
                        styledDialog.get().init(windowType, callback)
                    }
                }
            }
    }

    override fun destroy() {
        job?.cancel()
        destroyStyledDialog()
        stockDialog.destroy()
    }

    private fun destroyStyledDialog() {
        if (isStyledDialogActive) {
            isStyledDialogActive = false
            styledDialog.get().destroy()
        }
    }
}
