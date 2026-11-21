package com.maciasdxv.igglass.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.maciasdxv.igglass.R

/**
 * Las fotos de los posts de la vista previa. Son de @mha.mahamek y se usan con
 * su permiso, con la condición de que su nombre se vea: va en cada post, en
 * la invitación a seguir al dar me gusta y en About. No están bajo la licencia
 * MIT del proyecto (ver NOTICE).
 */
internal object PreviewPosts {

    /** El autor de las fotos. */
    const val CREATOR = "mha.mahamek"

    private val photos = listOf(
        R.drawable.preview_post_0,
        R.drawable.preview_post_1,
        R.drawable.preview_post_2,
        R.drawable.preview_post_3,
    )

    @Volatile
    var images: List<Bitmap> = emptyList()
        private set

    /** Foto de perfil de [CREATOR]. */
    @Volatile
    var avatar: Bitmap? = null
        private set

    fun load(context: Context) {
        val res = context.resources
        avatar = BitmapFactory.decodeResource(res, R.drawable.preview_avatar)
        images = photos.mapNotNull { BitmapFactory.decodeResource(res, it) }
    }
}
