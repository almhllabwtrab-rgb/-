package com.bir.accounts.print

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.bir.accounts.data.*
import com.bir.accounts.logic.dateStr
import com.bir.accounts.logic.durationStr
import com.bir.accounts.logic.money

object Statement {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun kind(i: Irrigation) =
        if (i.type == TYPE_HOURLY) "ساعات: ${i.minutes.durationStr()}" else "أجلة: ${i.ajalCount}"

    fun html(f: Farmer, ir: List<Irrigation>, pay: List<Payment>, remaining: Long): String {
        val sb = StringBuilder()
        sb.append("<html dir=\"rtl\" lang=\"ar\"><head><meta charset=\"utf-8\"><style>")
        sb.append("body{font-family:sans-serif;padding:16px}table{width:100%;border-collapse:collapse;margin-bottom:16px}")
        sb.append("td,th{border:1px solid #888;padding:6px;text-align:center;font-size:13px}th{background:#eee}</style></head><body>")
        sb.append("<h2>كشف حساب: ${esc(f.name)}</h2>")
        if (f.phone.isNotBlank()) sb.append("<p>الجوال: ${esc(f.phone)}</p>")
        sb.append("<p>المتبقي السابق: ${f.openingBalance.money()}</p>")
        sb.append("<h3>عمليات السقي</h3><table><tr><th>التاريخ</th><th>النوع</th><th>القيمة</th><th>الواصل</th><th>المتبقي</th></tr>")
        ir.forEach {
            sb.append("<tr><td>${it.date.dateStr()}</td><td>${kind(it)}</td><td>${it.total.money()}</td><td>${it.paid.money()}</td><td>${(it.total - it.paid).money()}</td></tr>")
        }
        sb.append("</table><h3>سندات السداد</h3><table><tr><th>التاريخ</th><th>المبلغ</th><th>ملاحظة</th></tr>")
        pay.forEach { sb.append("<tr><td>${it.date.dateStr()}</td><td>${it.amount.money()}</td><td>${esc(it.note)}</td></tr>") }
        sb.append("</table><h2>إجمالي المتبقي: ${remaining.money()}</h2>")
        sb.append("<p>تاريخ الكشف: ${System.currentTimeMillis().dateStr()}</p></body></html>")
        return sb.toString()
    }

    fun text(f: Farmer, ir: List<Irrigation>, pay: List<Payment>, remaining: Long): String {
        val sb = StringBuilder("كشف حساب: ${f.name}\n")
        sb.append("المتبقي السابق: ${f.openingBalance.money()}\n\nالسقي:\n")
        ir.forEach { sb.append("- ${it.date.dateStr()} | ${kind(it)} | ${it.total.money()} | واصل ${it.paid.money()}\n") }
        sb.append("\nالسداد:\n")
        pay.forEach { sb.append("- ${it.date.dateStr()} | ${it.amount.money()}\n") }
        sb.append("\nإجمالي المتبقي: ${remaining.money()}")
        return sb.toString()
    }

    private var keep: WebView? = null

    /** طباعة عبر خدمة الطباعة في أندرويد (ومنها «حفظ كملف PDF» ثم المشاركة). */
    fun print(activity: Activity, title: String, html: String) {
        val wv = WebView(activity)
        keep = wv
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                val pm = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
                pm.print(title, view.createPrintDocumentAdapter(title), PrintAttributes.Builder().build())
                keep = null
            }
        }
        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun share(activity: Activity, title: String, text: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        activity.startActivity(Intent.createChooser(i, title))
    }
}
