package com.pk.booking;

import android.util.Log;
import android.webkit.WebView;

/**
 * Temporary IRCTC DOM diagnostic helper for PK BOOKING.
 *
 * यह फाइल केवल IRCTC के visible input और dropdown की जानकारी पढ़ती है।
 * यह कोई station code नहीं भरती और किसी button पर click नहीं करती।
 * यह IRCTC ID या Password भी नहीं पढ़ती।
 */
public final class IrctcDomDiagnostics {

    private static final String TAG = "PK_IRCTC_DOM";

    private IrctcDomDiagnostics() {
        // No object required
    }

    public static void inspect(WebView webView) {

        if (webView == null) {
            Log.e(TAG, "WebView is null");
            return;
        }

        final String js =
                "(function(){"

                + "function vis(e){"
                + "if(!e)return false;"
                + "var r=e.getBoundingClientRect();"
                + "var s=getComputedStyle(e);"
                + "return r.width>0&&r.height>0"
                + "&&s.display!=='none'"
                + "&&s.visibility!=='hidden';"
                + "}"

                + "function clean(v){"
                + "return String(v||'')"
                + ".replace(/\\s+/g,' ')"
                + ".trim().slice(0,180);"
                + "}"

                + "var out=[];"

                // Visible input fields
                + "var inputs=[...document.querySelectorAll("
                + "'input,textarea,[contenteditable=true]')]"
                + ".filter(vis);"

                + "inputs.forEach(function(e,i){"
                + "out.push('INPUT['+i+'] tag='+e.tagName"
                + "+' type='+clean(e.type)"
                + "+' id='+clean(e.id)"
                + "+' name='+clean(e.name)"
                + "+' placeholder='+clean(e.getAttribute('placeholder'))"
                + "+' aria='+clean(e.getAttribute('aria-label'))"
                + "+' formcontrol='+clean(e.getAttribute('formcontrolname'))"
                + "+' value='+clean(e.value)"
                + "+' class='+clean(e.className));"
                + "});"

                // From and To wrapper details
                + "['#origin','#destination',"
                + "'p-autocomplete#origin',"
                + "'p-autocomplete#destination'].forEach(function(sel){"

                + "var e=document.querySelector(sel);"

                + "if(e){"

                + "out.push('WRAPPER '+sel"
                + "+' tag='+e.tagName"
                + "+' class='+clean(e.className)"
                + "+' text='+clean(e.innerText));"

                + "var inside=[...e.querySelectorAll('input')];"

                + "inside.forEach(function(x){"

                + "out.push(' CHILD_INPUT'"
                + "+' id='+clean(x.id)"
                + "+' placeholder='+clean(x.placeholder)"
                + "+' aria='+clean(x.getAttribute('aria-label'))"
                + "+' class='+clean(x.className));"

                + "});"

                + "}"

                + "});"

                // Visible station dropdown options
                + "var opts=[...document.querySelectorAll("
                + "'[role=option],[role=listbox] li,"
                + ".ui-autocomplete-items li,"
                + ".ng-option,mat-option')]"
                + ".filter(vis);"

                + "opts.slice(0,20).forEach(function(e,i){"

                + "out.push('OPTION['+i+'] text='"
                + "+clean(e.innerText||e.textContent)"
                + "+' class='+clean(e.className));"

                + "});"

                + "return out.length"
                + "?out.join('\\n')"
                + ":'NO_VISIBLE_INPUTS_OR_OPTIONS';"

                + "})();";

        webView.evaluateJavascript(js, value -> {

            Log.d(
                    TAG,
                    "DOM REPORT START\n"
                    + value
                    + "\nDOM REPORT END"
            );

        });
    }
}
