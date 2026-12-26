package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun WhatsAppBrandIcon(size: Dp = 24.dp, contentDescription: String? = "واتساب") {
    Image(
        painter = painterResource(id = R.drawable.ic_brand_whatsapp),
        contentDescription = contentDescription,
        modifier = Modifier.size(size),
    )
}

@Composable
fun WhatsAppBusinessBrandIcon(size: Dp = 24.dp, contentDescription: String? = "واتساب للأعمال") {
    Image(
        painter = painterResource(id = R.drawable.ic_brand_whatsapp_business),
        contentDescription = contentDescription,
        modifier = Modifier.size(size),
    )
}

@Composable
fun TelegramBrandIcon(size: Dp = 24.dp, contentDescription: String? = "تيليجرام") {
    Image(
        painter = painterResource(id = R.drawable.ic_brand_telegram),
        contentDescription = contentDescription,
        modifier = Modifier.size(size),
    )
}
