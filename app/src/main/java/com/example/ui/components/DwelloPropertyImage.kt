package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.network.DwelloNetworkClient

/**
 * Shared property image renderer using Coil with explicit versioned cache keys
 * so admin or landlord image updates appear immediately without stale disk cache masking.
 * Only renders the bundled fallback drawable when no remote URL is provided or on load failure.
 */
@Composable
fun DwelloRemotePropertyImage(
  imageUrl: String?,
  cacheVersion: String,
  placeholderResId: Int,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop
) {
  val context = LocalContext.current
  val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() }
  if (cleanUrl != null) {
    val request = remember(cleanUrl, cacheVersion) {
      DwelloNetworkClient.buildPropertyImageRequest(
        context = context,
        imageUrl = cleanUrl,
        cacheVersion = cacheVersion
      )
    }
    AsyncImage(
      model = request,
      contentDescription = contentDescription,
      placeholder = painterResource(id = placeholderResId),
      error = painterResource(id = placeholderResId),
      modifier = modifier,
      contentScale = contentScale
    )
  } else {
    Image(
      painter = painterResource(id = placeholderResId),
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale
    )
  }
}
