/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.R as materialR
import mozilla.components.support.ktx.android.content.getColorFromAttr
import org.mozilla.fenix.R

private const val CARD_RADIUS_DP = 22f
private const val SIDE_MARGIN_DP = 14f
private const val GROUP_GAP_DP = 6f
private const val HEADER_TEXT_SP = 13f
private const val TABLET_COLUMN_DP = 760

/**
 * Gives every settings screen the Quetta look: rows grouped into rounded cards on a dark sheet,
 * small uppercase grey section headers and icons tinted to match the text.
 */
object SubzeroPreferenceStyler : FragmentManager.FragmentLifecycleCallbacks() {

    /** Starts styling all preference screens shown by [fragmentManager] (and their children). */
    fun register(fragmentManager: FragmentManager) {
        fragmentManager.registerFragmentLifecycleCallbacks(this, true)
    }

    override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, savedInstanceState: Bundle?) {
        if (f !is PreferenceFragmentCompat) return
        val list = f.listView ?: return
        if (list.getTag(R.id.subzero_styled) == true) return
        list.setTag(R.id.subzero_styled, true)

        val context = list.context
        list.setBackgroundColor(context.getColorFromAttr(materialR.attr.colorSurfaceContainerLowest))
        (list.parent as? View)?.setBackgroundColor(context.getColorFromAttr(materialR.attr.colorSurfaceContainerLowest))
        list.addItemDecoration(GroupedCardDecoration(context))

        // On tablets, keep settings in a centered column like Quetta's sheet instead of edge to edge.
        val widthDp = context.resources.configuration.screenWidthDp
        if (widthDp > TABLET_COLUMN_DP) {
            val sidePx = ((widthDp - TABLET_COLUMN_DP) / 2 * context.resources.displayMetrics.density).toInt()
            list.setPadding(sidePx, list.paddingTop, sidePx, list.paddingBottom)
            list.clipToPadding = false
        }
        list.addOnChildAttachStateChangeListener(
            object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) = styleRow(list, view)

                override fun onChildViewDetachedFromWindow(view: View) = Unit
            }
        )
    }

    private fun styleRow(list: RecyclerView, view: View) {
        val preference = list.preferenceAt(list.getChildAdapterPosition(view)) ?: return
        val context = view.context
        // Rows draw on the card, so their own background must not paint over it.
        view.background?.let { if (preference !is PreferenceCategory) view.setBackgroundResource(rippleRes(context)) }

        if (preference is PreferenceCategory) {
            view.findViewById<TextView>(android.R.id.title)?.apply {
                isAllCaps = true
                setTextSize(TypedValue.COMPLEX_UNIT_SP, HEADER_TEXT_SP)
                setTextColor(context.getColorFromAttr(materialR.attr.colorOnSurfaceVariant))
            }
        } else {
            view.findViewById<ImageView>(android.R.id.icon)?.imageTintList =
                ColorStateList.valueOf(context.getColorFromAttr(materialR.attr.colorOnSurface))
        }
    }

    private fun rippleRes(context: Context): Int {
        val value = TypedValue()
        context.theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
        return value.resourceId
    }
}

private fun RecyclerView.preferenceAt(position: Int): Preference? {
    val adapter = adapter as? PreferenceGroupAdapter ?: return null
    if (position < 0 || position >= adapter.itemCount) return null
    return adapter.getItem(position)
}

/** Draws a rounded card behind each run of consecutive (non-header) preference rows. */
private class GroupedCardDecoration(context: Context) : RecyclerView.ItemDecoration() {
    private val density = context.resources.displayMetrics.density
    private val radius = CARD_RADIUS_DP * density
    private val side = (SIDE_MARGIN_DP * density).toInt()
    private val gap = (GROUP_GAP_DP * density).toInt()
    private val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColorFromAttr(materialR.attr.colorSurfaceContainerHigh) }
    private val path = Path()
    private val rect = RectF()

    private fun isRow(parent: RecyclerView, position: Int): Boolean {
        val preference = parent.preferenceAt(position) ?: return false
        return preference !is PreferenceCategory && preference.isVisible
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        outRect.left = side
        outRect.right = side
        if (isRow(parent, position)) {
            if (!isRow(parent, position - 1)) outRect.top = gap
            if (!isRow(parent, position + 1)) outRect.bottom = gap
        }
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || !isRow(parent, position)) continue

            val first = !isRow(parent, position - 1)
            val last = !isRow(parent, position + 1)
            val top = child.top + child.translationY
            val bottom = child.bottom + child.translationY
            rect.set(child.left.toFloat(), top, child.right.toFloat(), bottom)
            val radii =
                floatArrayOf(
                    if (first) radius else 0f, if (first) radius else 0f,
                    if (first) radius else 0f, if (first) radius else 0f,
                    if (last) radius else 0f, if (last) radius else 0f,
                    if (last) radius else 0f, if (last) radius else 0f,
                )
            path.reset()
            path.addRoundRect(rect, radii, Path.Direction.CW)
            canvas.drawPath(path, paint)
        }
    }
}
