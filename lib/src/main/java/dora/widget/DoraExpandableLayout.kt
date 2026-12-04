package dora.widget

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import dora.widget.expandablelayout.R

class DoraExpandableLayout @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : LinearLayout(context, attrs, defStyle) {

    private val header: LinearLayout
    private val titleView: TextView
    private val arrow: ImageView
    private val contentContainer: FrameLayout

    private var isExpanded = false
    private var animDuration = 300L
    private var arrowDownRes = R.drawable.dview_chevron_down
    private var arrowUpRes = R.drawable.dview_chevron_up

    var onToggle: ((expanded: Boolean) -> Unit)? = null

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.dview_expandable_layout, this, true)
        header = findViewById(R.id.collapsible_header)
        titleView = findViewById(R.id.expandable_title)
        arrow = findViewById(R.id.expandable_arrow)
        contentContainer = findViewById(R.id.expandable_content)

        attrs?.let {
            val a = context.obtainStyledAttributes(it, R.styleable.DoraExpandableLayout)

            // 1. 解析基础属性
            titleView.text = a.getString(R.styleable.DoraExpandableLayout_dview_el_titleText) ?: ""
            isExpanded = a.getBoolean(R.styleable.DoraExpandableLayout_dview_el_startExpanded, false)
            animDuration = a.getInt(R.styleable.DoraExpandableLayout_dview_el_animationDuration, 300).toLong()
            arrowDownRes = a.getResourceId(
                R.styleable.DoraExpandableLayout_dview_el_arrowDown,
                R.drawable.dview_chevron_down
            )
            arrowUpRes = a.getResourceId(
                R.styleable.DoraExpandableLayout_dview_el_arrowUp,
                R.drawable.dview_chevron_up
            )

            // 解析标题颜色和大小 (注意：这里使用了更新后的属性名 titleTextColor / titleTextSize)
            if (a.hasValue(R.styleable.DoraExpandableLayout_dview_el_titleTextColor)) {
                titleView.setTextColor(a.getColor(R.styleable.DoraExpandableLayout_dview_el_titleTextColor, 0xFF000000.toInt()))
            }
            if (a.hasValue(R.styleable.DoraExpandableLayout_dview_el_titleTextSize)) {
                titleView.textSize = a.getDimension(R.styleable.DoraExpandableLayout_dview_el_titleTextSize, 16f)
            }

            // 2. 解析新增的 Tint 和 Background 属性
            // 箭头图标着色
            if (a.hasValue(R.styleable.DoraExpandableLayout_dview_el_arrowTintColor)) {
                val tintColor = a.getColorStateList(R.styleable.DoraExpandableLayout_dview_el_arrowTintColor)
                // 使用 ImageViewCompat 确保低版本兼容性
                ImageViewCompat.setImageTintList(arrow, tintColor)
            }

            // 标题区域背景着色
            if (a.hasValue(R.styleable.DoraExpandableLayout_dview_el_headerBackground)) {
                val headerBg = a.getColorStateList(R.styleable.DoraExpandableLayout_dview_el_headerBackground)
                // 使用 ViewCompat 确保低版本兼容性
                ViewCompat.setBackgroundTintList(header, headerBg)
            }

            // 内容区域背景着色
            if (a.hasValue(R.styleable.DoraExpandableLayout_dview_el_contentBackground)) {
                val contentBg = a.getColorStateList(R.styleable.DoraExpandableLayout_dview_el_contentBackground)
                ViewCompat.setBackgroundTintList(contentContainer, contentBg)
            }

            a.recycle() // 务必回收 TypedArray
        }

        arrow.setImageResource(if (isExpanded) arrowUpRes else arrowDownRes)
        contentContainer.isVisible = isExpanded

        header.setOnClickListener { toggle() }
    }

    // --- 对外暴露的 Setter 方法 ---

    fun setTitle(text: CharSequence) { titleView.text = text }

    fun setTitleColor(@ColorInt color: Int) {
        titleView.setTextColor(color)
    }

    fun setTitleSize(sizeSp: Float) {
        titleView.textSize = sizeSp
    }

    /** 动态设置箭头图标颜色 */
    fun setArrowTintColor(@ColorInt color: Int) {
        ImageViewCompat.setImageTintList(arrow, ColorStateList.valueOf(color))
    }

    /** 动态设置标题区域背景色 */
    fun setHeaderBackground(@ColorInt color: Int) {
        ViewCompat.setBackgroundTintList(header, ColorStateList.valueOf(color))
    }

    /** 动态设置内容区域背景色 */
    fun setContentBackground(@ColorInt color: Int) {
        ViewCompat.setBackgroundTintList(contentContainer, ColorStateList.valueOf(color))
    }

    fun setContent(view: View) {
        contentContainer.removeAllViews()
        contentContainer.addView(view)
        contentContainer.visibility = if (isExpanded) View.VISIBLE else View.GONE
    }

    fun setContentText(text: CharSequence, @ColorInt textColor: Int, textSize: Float) {
        contentContainer.removeAllViews()
        val textView = TextView(context).apply {
            this.text = text
            this.setTextColor(textColor)
            this.textSize = textSize
            this.layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
            )
        }
        contentContainer.addView(textView)
        contentContainer.visibility = if (isExpanded) View.VISIBLE else View.GONE
    }

    fun toggle() {
        if (isExpanded) collapse() else expand()
    }

    fun expand() {
        if (isExpanded) return
        contentContainer.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        val targetHeight = contentContainer.measuredHeight
        contentContainer.layoutParams.height = 0
        contentContainer.visibility = View.VISIBLE

        val animator = ValueAnimator.ofInt(0, targetHeight)
        animator.duration = animDuration
        animator.addUpdateListener { valueAnimator ->
            val h = valueAnimator.animatedValue as Int
            contentContainer.layoutParams.height = h
            contentContainer.requestLayout()
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                arrow.setImageResource(arrowUpRes)
            }
        })
        animator.start()
        isExpanded = true
        onToggle?.invoke(true)
    }

    fun collapse() {
        if (!isExpanded) return
        val initialHeight = contentContainer.height
        val animator = ValueAnimator.ofInt(initialHeight, 0)
        animator.duration = animDuration
        animator.addUpdateListener { valueAnimator ->
            val h = valueAnimator.animatedValue as Int
            contentContainer.layoutParams.height = h
            contentContainer.requestLayout()
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                contentContainer.visibility = View.GONE
                arrow.setImageResource(arrowDownRes)
            }
        })
        animator.start()
        isExpanded = false
        onToggle?.invoke(false)
    }
}