package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey) {
    "mens_fashion" -> Icons.Filled.Checkroom
    "womens_fashion" -> Icons.Filled.ShoppingBag
    "baby_kids" -> Icons.Filled.ChildCare
    "electronics" -> Icons.Filled.Headphones
    "mobile" -> Icons.Filled.Smartphone
    "home_living" -> Icons.Filled.Chair
    "beauty" -> Icons.Filled.Spa
    "grocery" -> Icons.Filled.LocalGroceryStore
    "sports" -> Icons.Filled.FitnessCenter
    "watches" -> Icons.Filled.Watch
    "shoes_bags" -> Icons.Filled.Work
    "automotive" -> Icons.Filled.DirectionsCar
    "books" -> Icons.AutoMirrored.Filled.MenuBook
    else -> Icons.Filled.Inventory2
}

@Composable
fun QuonoImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    when {
        imageKey.startsWith("http://") || imageKey.startsWith("https://") || imageKey.startsWith("content://") -> {
            AsyncImage(
                model = imageKey,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        imageKey == "banner_flash" -> {
            Image(
                painter = painterResource(id = R.drawable.img_banner_flash_sale),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        imageKey == "banner_fashion" -> {
            Image(
                painter = painterResource(id = R.drawable.img_banner_fashion),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        imageKey == "banner_essentials" -> {
            Image(
                painter = painterResource(id = R.drawable.img_banner_essentials),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        else -> {
            val (colors, icon) = when (imageKey) {
                "prod_phone" -> listOf(Color(0xFFFFEDE0), Color(0xFFFFD4B8)) to Icons.Filled.PhoneAndroid
                "prod_earbuds" -> listOf(Color(0xFFEDF2FF), Color(0xFFD8E4FF)) to Icons.Filled.Headphones
                "prod_watch" -> listOf(Color(0xFFECFDF5), Color(0xFFD1FAE5)) to Icons.Filled.Watch
                "prod_panjabi" -> listOf(Color(0xFFFFF8E1), Color(0xFFFFE4A8)) to Icons.Filled.Checkroom
                "prod_saree" -> listOf(Color(0xFFFDF2F8), Color(0xFFFBCFE8)) to Icons.Filled.ShoppingBag
                "prod_sneakers" -> listOf(Color(0xFFF3F4F6), Color(0xFFE5E7EB)) to Icons.Filled.DirectionsBike
                "prod_backpack" -> listOf(Color(0xFFEEF2FF), Color(0xFFE0E7FF)) to Icons.Filled.Backpack
                "prod_skincare" -> listOf(Color(0xFFFFF1F2), Color(0xFFFFE4E6)) to Icons.Filled.Spa
                "prod_grocery" -> listOf(Color(0xFFF0FDF4), Color(0xFFDCFCE7)) to Icons.Filled.LocalGroceryStore
                "prod_lamp" -> listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7)) to Icons.Filled.Lightbulb
                "prod_baby" -> listOf(Color(0xFFF0F9FF), Color(0xFFE0F2FE)) to Icons.Filled.ChildCare
                "prod_sports" -> listOf(Color(0xFFFAF5FF), Color(0xFFF3E8FF)) to Icons.Filled.FitnessCenter
                "prod_auto" -> listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0)) to Icons.Filled.DirectionsCar
                "prod_books" -> listOf(Color(0xFFFFF7ED), Color(0xFFFFEDD5)) to Icons.AutoMirrored.Filled.MenuBook
                else -> listOf(Color(0xFFFFF1E6), Color(0xFFFFDEC4)) to Icons.Filled.Inventory2
            }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = Color(0xFFFF6B00),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
