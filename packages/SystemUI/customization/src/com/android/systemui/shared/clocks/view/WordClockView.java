package com.android.systemui.shared.clocks.view;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.TypefaceSpan;
import android.util.AttributeSet;
import android.widget.TextView;

import com.android.systemui.customization.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WordClockView extends TextView {
    public WordClockView(Context context) {
        super(context);
        init();
    }

    public WordClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public WordClockView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        updateClock();
    }

    public void refreshTime() {
        updateClock();
    }

    private void updateClock() {
        String currentTime = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
        String[] timeParts = currentTime.split(":");
        String hour = timeParts[0];
        String minute = timeParts[1].split(" ")[0];

        String hourInWords = convertToWords(Integer.parseInt(hour));
        String minuteInWords = "00".equals(minute)
                ? "O'Clock" : convertToWords(Integer.parseInt(minute));

        // Set only the hour and minute in words
        if (getMaxLines() != 2) {
            minuteInWords = minuteInWords.replace('-', '\n');
        }
        SpannableString text = new SpannableString(hourInWords + "\n" + minuteInWords);
        text.setSpan(new TypefaceSpan(getResources().getFont(R.font.host_grotesk_semibold)),
                0, hourInWords.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        setText(text);
    }

    private String convertToWords(int num) {
        String[] words = {
                "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
                "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
                "Seventeen", "Eighteen", "Nineteen", "Twenty", "Twenty-One", "Twenty-Two",
                "Twenty-Three", "Twenty-Four", "Twenty-Five", "Twenty-Six", "Twenty-Seven",
                "Twenty-Eight", "Twenty-Nine", "Thirty", "Thirty-One", "Thirty-Two",
                "Thirty-Three", "Thirty-Four", "Thirty-Five", "Thirty-Six", "Thirty-Seven",
                "Thirty-Eight", "Thirty-Nine", "Forty", "Forty-One", "Forty-Two",
                "Forty-Three", "Forty-Four", "Forty-Five", "Forty-Six", "Forty-Seven",
                "Forty-Eight", "Forty-Nine", "Fifty", "Fifty-One", "Fifty-Two", "Fifty-Three",
                "Fifty-Four", "Fifty-Five", "Fifty-Six", "Fifty-Seven", "Fifty-Eight",
                "Fifty-Nine"
        };
        return num < words.length ? words[num] : "";
    }
}
