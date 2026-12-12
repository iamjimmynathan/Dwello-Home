package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.PropertyItem
import com.example.ui.AsyncResourceState
import com.example.ui.components.DwelloHeader
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground

@Composable
fun FavouritesScreen(
  currentLanguage: AppLanguage,
  favouritesState: AsyncResourceState<List<PropertyItem>>,
  favouriteIds: Set<String>,
  favouriteActionIds: Set<String>,
  imageRefreshVersion: Long,
  onLanguageToggle: () -> Unit,
  onRefreshFavourites: () -> Unit,
  onToggleFavourite: (String) -> Unit,
  onOpenPropertyDetails: (PropertyItem) -> Unit,
  onSendEnquiry: (PropertyItem) -> Unit,
  onBrowseProperties: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MainBackgroundWhite)
  ) {
    DwelloHeader(
      currentLanguage = currentLanguage,
      onLanguageToggle = onLanguageToggle
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("favourites_list"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (currentLanguage == AppLanguage.ENGLISH) "Saved Properties" else "Houses Wey You Save",
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = DeepNavyText
              )
            )
            Text(
              text = "Compare homes you shortlisted across Benin City",
              style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
            )
          }
          IconButton(
            onClick = onRefreshFavourites,
            modifier = Modifier.testTag("favourites_refresh_button")
          ) {
            Icon(Icons.Default.Refresh, contentDescription = "Refresh saved properties", tint = SkyBluePrimary)
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      when (favouritesState) {
        is AsyncResourceState.Idle,
        is AsyncResourceState.Loading -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
              border = BorderStroke(1.dp, SoftBlueBorder)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                CircularProgressIndicator(color = SkyBluePrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Loading saved homes...", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }

        is AsyncResourceState.Error -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFECACA))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626))
                Spacer(modifier = Modifier.height(8.dp))
                Text(favouritesState.message, color = Color(0xFF991B1B))
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onRefreshFavourites, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
                  Text("Retry")
                }
              }
            }
          }
        }

        is AsyncResourceState.Success -> {
          val list = favouritesState.data
          if (list.isEmpty()) {
            item {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("favourites_empty_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = SkyBluePrimary,
                    modifier = Modifier.size(42.dp)
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text = "No Saved Properties Yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Tap the heart icon on any listing in Benin City to save it for later inspection.",
                    style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                  )
                  Spacer(modifier = Modifier.height(16.dp))
                  Button(
                    onClick = onBrowseProperties,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("favourites_browse_button")
                  ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Browse Benin City Houses", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          } else {
            items(list, key = { it.id }) { prop ->
              DiscoveryPropertyCard(
                property = prop,
                currentLanguage = currentLanguage,
                isFavourite = favouriteIds.contains(prop.id) || true,
                isFavouriteLoading = favouriteActionIds.contains(prop.id),
                onToggleFavourite = { onToggleFavourite(prop.id) },
                onViewDetails = { onOpenPropertyDetails(prop) },
                onSendEnquiry = { onSendEnquiry(prop) },
                modifier = Modifier.padding(bottom = 12.dp),
                imageCacheVersion = "${prop.updatedAt}#$imageRefreshVersion"
              )
            }
          }
        }
      }
    }
  }
}
