package com.kvrae.easykitchen.presentation.miscellaneous.components

import android.util.Log
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

private const val TAG = "TermsAndConditionsText"

/**
 * Terms and Conditions component with clickable links
 * @param modifier The modifier for the component
 * @param onPrivacyClick Callback when privacy policy link is clicked
 * @param onTermsClick Callback when terms & conditions link is clicked
 * @param contentAlpha Alpha value for fade-in animation support
 */
@Suppress("DEPRECATION")
@Composable
fun TermsAndConditionsText(
    modifier: Modifier = Modifier,
    onPrivacyClick: () -> Unit = {},
    onTermsClick: () -> Unit = {},
    contentAlpha: Float = 1f
) {
    // One sentence per language, with the two links found inside it (word order differs).
    val terms = stringResource(R.string.shell_terms)
    val privacy = stringResource(R.string.shell_privacy)
    val sentence = stringResource(R.string.shell_terms_agreement, terms, privacy)
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
    val annotatedString = buildAnnotatedString {
        append(sentence)
        listOf(terms to "TERMS", privacy to "PRIVACY").forEach { (link, tag) ->
            val start = sentence.indexOf(link)
            if (start >= 0) {
                val end = start + link.length
                addStyle(linkStyle, start, end)
                addStringAnnotation(tag = tag, annotation = tag.lowercase(), start = start, end = end)
            }
        }
    }

    ClickableText(
        text = annotatedString,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        ),
        modifier = modifier,
        onClick = { offset ->
            Log.d(TAG, "Clicked at offset: $offset")
            annotatedString.getStringAnnotations(
                start = offset,
                end = offset
            ).forEach { annotation ->
                Log.d(TAG, "Found annotation: tag=${annotation.tag}")
            }

            annotatedString.getStringAnnotations(
                start = offset,
                end = offset
            ).firstOrNull()?.let { annotation ->
                when (annotation.tag) {
                    "TERMS" -> {
                        Log.d(TAG, "Terms clicked")
                        onTermsClick()
                    }

                    "PRIVACY" -> {
                        Log.d(TAG, "Privacy clicked")
                        onPrivacyClick()
                    }
                }
            }
        }
    )
}
