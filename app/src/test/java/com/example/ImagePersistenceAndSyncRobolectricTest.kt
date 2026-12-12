package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import com.example.data.AndroidContentResolverImageDataSource
import com.example.data.AuthAccountRole
import com.example.data.DwelloApiResult
import com.example.data.DwelloRepository
import com.example.data.DwelloSupportConfig
import com.example.data.InMemoryConfirmedPropertyImagesStore
import com.example.data.InMemoryPropertyImageDataSource
import com.example.data.InMemorySessionTokenStore
import com.example.data.PreparedUploadImage
import com.example.data.PropertyImageDataSource
import com.example.data.PropertyPhotoRecord
import com.example.data.PropertySubmissionResult
import com.example.data.RentalPeriod
import com.example.data.SelectedPhotoItem
import com.example.data.SharedPreferencesConfirmedPropertyImagesStore
import com.example.network.DwelloNetworkClient
import com.example.network.DwelloNetworkConfig
import com.example.ui.AsyncResourceState
import com.example.ui.DwelloViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImagePersistenceAndSyncRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Before
  fun configureOfflineCoil() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tinyPng = byteArrayOf(
      0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
      0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
      0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
      0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(),
      0x89.toByte(), 0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41,
      0x54, 0x78, 0x9C.toByte(), 0x63, 0x00, 0x01, 0x00, 0x00,
      0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, 0xB4.toByte(), 0x00,
      0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(),
      0x42, 0x60, 0x82.toByte()
    )
    val client = OkHttpClient.Builder()
      .addInterceptor { chain ->
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body(tinyPng.toResponseBody("image/png".toMediaType()))
          .build()
      }
      .build()
    Coil.setImageLoader(ImageLoader.Builder(context).okHttpClient(client).build())
  }

  private class FakePickerRegistryOwner : ActivityResultRegistryOwner {
    var nextMultiPickUris: List<Uri> = emptyList()

    override val activityResultRegistry: ActivityResultRegistry = object : ActivityResultRegistry() {
      @Suppress("UNCHECKED_CAST")
      override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?
      ) {
        if (contract is androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia) {
          dispatchResult(requestCode, nextMultiPickUris as O)
        } else {
          dispatchResult(requestCode, null as O)
        }
      }
    }
  }

  private fun createRepoWithHandler(
    tokenStore: InMemorySessionTokenStore = InMemorySessionTokenStore(),
    confirmedStore: com.example.data.ConfirmedPropertyImagesStore = InMemoryConfirmedPropertyImagesStore(),
    handler: (method: String, path: String, body: String, auth: String?) -> Pair<Int, String>
  ): Pair<DwelloRepository, CopyOnWriteArrayList<String>> {
    val calls = CopyOnWriteArrayList<String>()
    val interceptor = Interceptor { chain ->
      val req = chain.request()
      val buf = Buffer()
      req.body?.writeTo(buf)
      val path = req.url.encodedPath
      calls.add("${req.method} $path")
      val (code, json) = handler(req.method, path, buf.readUtf8(), req.header("Authorization"))
      Response.Builder()
        .request(req)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(if (code in 200..299) "OK" else "Error")
        .body(json.toResponseBody("application/json".toMediaType()))
        .build()
    }
    val apiService = DwelloNetworkClient.createApiService(
      tokenStore = tokenStore,
      baseUrl = DwelloNetworkConfig.BASE_URL,
      extraInterceptors = listOf(interceptor)
    )
    val repo = DwelloRepository(
      apiService = apiService,
      tokenStore = tokenStore,
      imageDataSource = InMemoryPropertyImageDataSource(
        fallbackSampleBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
      ),
      confirmedImagesStore = confirmedStore
    )
    return repo to calls
  }

  @Test
  fun testBuildConfigBaseUrlAndSupportPhoneMatchProductionContract() {
    assertEquals(
      "https://dwellohomes-api.jimmynathan11.workers.dev/",
      BuildConfig.DWELLO_API_BASE_URL
    )
    assertEquals(
      "https://dwellohomes-api.jimmynathan11.workers.dev/",
      DwelloNetworkConfig.BASE_URL
    )
    assertEquals("09155259017", DwelloSupportConfig.SUPPORT_PHONE)
  }

  @Test
  fun testWorkerCamelCaseUploadAndDeleteResponsesParseCorrectly() = runBlocking {
    val tokenStore = InMemorySessionTokenStore().apply {
      saveSessionToken("landlord-jwt", null)
    }
    var uploadIndex = 0
    val (repo, _) = createRepoWithHandler(tokenStore) { method, path, _, _ ->
      when {
        method == "POST" && path == "/api/properties" -> 201 to """
          {"property_id":"prop_live_1","moderation_status":"pending_approval"}
        """.trimIndent()
        method == "POST" && path == "/api/properties/prop_live_1/images" -> {
          val order = uploadIndex++
          val firstObj = """{"id":"img_0","propertyId":"prop_live_1","imageKey":"properties/prop_live_1/0.jpg","url":"/api/images/properties%2Fprop_live_1%2F0.jpg","displayOrder":0,"createdAt":"2026-11-20T09:00:00Z"}"""
          val secondObj = """{"id":"img_1","propertyId":"prop_live_1","imageKey":"properties/prop_live_1/1.jpg","url":"/api/images/properties%2Fprop_live_1%2F1.jpg","displayOrder":1,"createdAt":"2026-11-20T09:00:02Z"}"""
          val uploaded = if (order == 0) firstObj else secondObj
          val all = if (order == 0) "[$firstObj]" else "[$firstObj,$secondObj]"
          201 to """
            {
              "propertyId": "prop_live_1",
              "uploaded": [$uploaded],
              "images": $all
            }
          """.trimIndent()
        }
        method == "DELETE" && path == "/api/properties/prop_live_1/images/img_0" -> 200 to """
          {"ok": true, "deletedImageId": "img_0"}
        """.trimIndent()
        else -> 404 to "{}"
      }
    }

    val submitResult = repo.createPropertyWithImages(
      title = "Executive 2-Bedroom in GRA",
      propertyTypeDisplay = "2 Bedroom",
      bedrooms = 2,
      bathrooms = 2,
      rentAmount = 750000L,
      rentalPeriod = RentalPeriod.YEARLY,
      description = "Borehole and prepaid meter",
      neighbourhood = "GRA",
      fullAddress = "4 Boundary Road",
      landmark = "Golf Course",
      photos = listOf(
        SelectedPhotoItem("content://media/0", "image/jpeg", "front.jpg"),
        SelectedPhotoItem("content://media/1", "image/png", "room.png")
      )
    )

    assertTrue(submitResult is PropertySubmissionResult.Success)
    val uploaded = (submitResult as PropertySubmissionResult.Success).uploadedImages
    assertEquals(2, uploaded.size)
    assertEquals(listOf("img_0", "img_1"), uploaded.map { it.id })
    assertEquals(
      listOf(
        "https://dwellohomes-api.jimmynathan11.workers.dev/api/images/properties%2Fprop_live_1%2F0.jpg",
        "https://dwellohomes-api.jimmynathan11.workers.dev/api/images/properties%2Fprop_live_1%2F1.jpg"
      ),
      uploaded.map { it.imageUrl }
    )
    assertEquals(listOf(0, 1), uploaded.map { it.displayOrder })

    val delRes = repo.deletePropertyImage("prop_live_1", "img_0")
    assertTrue(delRes is DwelloApiResult.Success)
  }

  @Test
  fun testLandlordImagesPersistAcrossAppRestartAndReloginEvenWhenGetLandlordOmitsImagesAndDetailReturns403() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("dwello_confirmed_property_images_v1", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()

    val prefsStore = SharedPreferencesConfirmedPropertyImagesStore(context)
    val tokenStore = InMemorySessionTokenStore()
    var uploadSeq = 0

    fun buildRepo(): DwelloRepository {
      val (repo, _) = createRepoWithHandler(tokenStore, prefsStore) { method, path, body, auth ->
        when {
          method == "POST" && path == "/api/auth/login" -> {
            val uid = if (body.contains("8099988776")) "landlord_A" else "landlord_B"
            200 to """
              {
                "success": true,
                "token": "tok-$uid",
                "user": {"id":"$uid","full_name":"Landlord User","phone":"+2348099988776","role":"landlord"}
              }
            """.trimIndent()
          }
          method == "GET" && path == "/api/auth/me" -> {
            val uid = if (auth?.contains("landlord_A") == true) "landlord_A" else "landlord_B"
            200 to """
              {
                "success": true,
                "user": {"id":"$uid","full_name":"Landlord User","phone":"+2348099988776","role":"landlord"}
              }
            """.trimIndent()
          }
          method == "POST" && path == "/api/auth/logout" -> 200 to """{"success":true}"""
          method == "POST" && path == "/api/properties" -> 201 to """
            {"property_id":"p_no_list_img","moderation_status":"pending_approval"}
          """.trimIndent()
          method == "POST" && path == "/api/properties/p_no_list_img/images" -> {
            val order = uploadSeq++
            201 to """
              {
                "propertyId":"p_no_list_img",
                "uploaded":[{"id":"img_p_$order","propertyId":"p_no_list_img","imageKey":"properties/p_no_list_img/$order.jpg","url":"/api/images/properties%2Fp_no_list_img%2F$order.jpg","displayOrder":$order}]
              }
            """.trimIndent()
          }
          // Simulates real Cloudflare Worker behavior: GET /api/landlord/properties omits images array
          method == "GET" && path == "/api/landlord/properties" -> 200 to """
            {
              "success": true,
              "properties": [
                {
                  "id":"p_no_list_img",
                  "landlordId":"landlord_A",
                  "title":"Landlord Villa in Ugbowo",
                  "propertyType":"2_bedroom",
                  "bedrooms":2,
                  "bathrooms":2,
                  "rentAmount":650000,
                  "rentPeriod":"yearly",
                  "description":"Verified villa",
                  "neighbourhood":"Ugbowo",
                  "moderationStatus":"pending_approval",
                  "availabilityStatus":"available"
                }
              ]
            }
          """.trimIndent()
          // Simulates real Cloudflare Worker behavior: GET /api/properties/{id} rejects landlord tokens
          method == "GET" && path == "/api/properties/p_no_list_img" -> 403 to """
            {"success":false,"message":"Tenant access only"}
          """.trimIndent()
          method == "GET" && path == "/api/landlord/enquiries" -> 200 to """{"success":true,"enquiries":[]}"""
          else -> 404 to "{}"
        }
      }
      return repo
    }

    // 1. Landlord A logs in, creates property with 2 photos, then logs out
    tokenStore.saveSessionToken("tok-landlord_A", null)
    val repo1 = buildRepo()
    val vm1 = DwelloViewModel(repo1)
    Thread.sleep(250)
    vm1.createProperty(
      title = "Landlord Villa in Ugbowo",
      propertyTypeDisplay = "2 Bedroom",
      bedrooms = 2,
      bathrooms = 2,
      rentAmount = 650000L,
      rentalPeriod = RentalPeriod.YEARLY,
      description = "Verified villa",
      neighbourhood = "Ugbowo",
      fullAddress = "10 Campus Road",
      landmark = "UNIBEN",
      selectedPhotos = listOf(
        SelectedPhotoItem("content://media/10", "image/jpeg", "front.jpg"),
        SelectedPhotoItem("content://media/11", "image/jpeg", "room.jpg")
      )
    )
    Thread.sleep(400)
    vm1.logout()
    Thread.sleep(200)

    // 2. Simulate full app restart with brand-new Repository + ViewModel, re-login Landlord A
    val repoAfterRestart = buildRepo()
    val vmAfterRestart = DwelloViewModel(repoAfterRestart)
    vmAfterRestart.login("+2348099988776", "SecretPass1!".toCharArray())
    Thread.sleep(500)

    val restoredState = vmAfterRestart.uiState.value.landlordPropertiesState as AsyncResourceState.Success
    assertEquals(1, restoredState.data.size)
    val restoredProp = restoredState.data.first()
    assertEquals(
      listOf(
        "https://dwellohomes-api.jimmynathan11.workers.dev/api/images/properties%2Fp_no_list_img%2F0.jpg",
        "https://dwellohomes-api.jimmynathan11.workers.dev/api/images/properties%2Fp_no_list_img%2F1.jpg"
      ),
      restoredProp.photoUris
    )
    assertEquals(listOf("img_p_0", "img_p_1"), restoredProp.serverImages.map { it.id })

    // 3. Verify another landlord user cannot access Landlord A's confirmed image store
    val otherLandlordImages = repoAfterRestart.getConfirmedImagesForProperty("landlord_B", "p_no_list_img")
    assertTrue(otherLandlordImages.isEmpty())
  }

  @Test
  fun testAdminUpdatedImagesSyncIntoListAndCacheKeysDifferByVersion() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val url = "https://dwellohomes-api.jimmynathan11.workers.dev/api/images/properties%2Fp_admin%2Fcover.jpg"

    val reqV1 = DwelloNetworkClient.buildPropertyImageRequest(context, url, "2026-11-20T09:00:00Z#1")
    val reqV2 = DwelloNetworkClient.buildPropertyImageRequest(context, url, "2026-11-20T10:00:00Z#2")
    assertNotEquals(reqV1.memoryCacheKey, reqV2.memoryCacheKey)
    assertNotEquals(reqV1.diskCacheKey, reqV2.diskCacheKey)

    var adminVersion = 1
    val tokenStore = InMemorySessionTokenStore().apply {
      saveSessionToken("tenant-jwt", null)
    }
    val (repo, _) = createRepoWithHandler(tokenStore) { method, path, _, _ ->
      when {
        method == "GET" && path == "/api/auth/me" -> 200 to """
          {"success":true,"user":{"id":"t1","full_name":"Tenant","phone":"+2348031234567","role":"tenant"}}
        """.trimIndent()
        method == "GET" && path == "/api/properties" -> {
          val imgKey = if (adminVersion == 1) "properties/p_admin/v1.jpg" else "properties/p_admin/v3.jpg"
          val updated = if (adminVersion == 1) "2026-11-20T09:00:00Z" else "2026-11-20T11:00:00Z"
          200 to """
            {
              "success": true,
              "properties": [
                {
                  "id":"p_admin",
                  "title":"Admin Updated Flat",
                  "property_type":"2_bedroom",
                  "bedrooms":2,
                  "bathrooms":2,
                  "rent_amount":550000,
                  "rent_period":"yearly",
                  "description":"Clean flat",
                  "neighbourhood":"GRA",
                  "moderation_status":"approved",
                  "availability_status":"available",
                  "updated_at":"$updated",
                  "images":[{"id":"img_v$adminVersion","image_key":"$imgKey","display_order":0}]
                }
              ]
            }
          """.trimIndent()
        }
        method == "GET" && path == "/api/properties/p_admin" -> 200 to """
          {
            "success": true,
            "property": {
              "id":"p_admin",
              "title":"Admin Updated Flat",
              "property_type":"2_bedroom",
              "bedrooms":2,
              "bathrooms":2,
              "rent_amount":550000,
              "rent_period":"yearly",
              "description":"Clean flat",
              "neighbourhood":"GRA",
              "moderation_status":"approved",
              "availability_status":"available",
              "updated_at":"2026-11-20T10:00:00Z"
            },
            "images":[{"id":"img_v2","image_key":"properties/p_admin/v2_admin.jpg","display_order":0}]
          }
        """.trimIndent()
        method == "GET" && path == "/api/favourites" -> 200 to """{"success":true,"properties":[]}"""
        method == "GET" && path == "/api/tenant/enquiries" -> 200 to """{"success":true,"enquiries":[]}"""
        else -> 404 to "{}"
      }
    }

    val vm = DwelloViewModel(repo)
    Thread.sleep(350)
    val initialList = (vm.uiState.value.approvedPropertiesState as AsyncResourceState.Success).data
    assertTrue(initialList.first().photoUris.first().endsWith("v1.jpg"))
    val versionBeforeDetail = vm.uiState.value.imageRefreshVersion

    // Open details -> returns admin's new v2 image and syncs it right back into the list!
    vm.openPropertyDetails(initialList.first())
    Thread.sleep(300)
    val listAfterDetail = (vm.uiState.value.approvedPropertiesState as AsyncResourceState.Success).data
    assertTrue(listAfterDetail.first().photoUris.first().endsWith("v2_admin.jpg"))
    assertEquals("2026-11-20T10:00:00Z", listAfterDetail.first().updatedAt)
    assertTrue(vm.uiState.value.imageRefreshVersion > versionBeforeDetail)

    // Admin updates again on Worker while app resumes in foreground -> v3 appears silently!
    adminVersion = 2
    val versionBeforeForeground = vm.uiState.value.imageRefreshVersion
    vm.refreshOnForeground()
    Thread.sleep(300)
    val listAfterForeground = (vm.uiState.value.approvedPropertiesState as AsyncResourceState.Success).data
    assertTrue(listAfterForeground.first().photoUris.first().endsWith("v3.jpg"))
    assertTrue(vm.uiState.value.imageRefreshVersion > versionBeforeForeground)
  }

  @Test
  fun testEditPropertyPreservesDialogAndSelectedPhotoOnUploadFailureThenClosesOnSuccess() {
    val registryOwner = FakePickerRegistryOwner()
    var failUploadNext = true
    var listingTitle = "Original Title"
    var serverImageCount = 1

    val tokenStore = InMemorySessionTokenStore().apply {
      saveSessionToken("landlord-jwt", "2027-01-01T00:00:00Z")
    }
    val (repo, _) = createRepoWithHandler(tokenStore) { method, path, _, _ ->
      when {
        method == "GET" && path == "/api/auth/me" -> 200 to """
          {"success":true,"user":{"id":"usr_edit_1","full_name":"Chief Landlord","phone":"+2348099988776","role":"landlord"}}
        """.trimIndent()
        method == "GET" && path == "/api/landlord/properties" -> {
          val imgArr = (0 until serverImageCount).joinToString(",") { idx ->
            """{"id":"srv_img_$idx","image_key":"properties/prop_edit_1/$idx.jpg","display_order":$idx}"""
          }
          200 to """
            {
              "success": true,
              "properties": [
                {
                  "id":"prop_edit_1",
                  "title":"$listingTitle",
                  "property_type":"2_bedroom",
                  "bedrooms":2,
                  "bathrooms":2,
                  "rentAmount":500000,
                  "rentPeriod":"yearly",
                  "description":"Original description",
                  "neighbourhood":"GRA",
                  "moderationStatus":"pending_approval",
                  "availabilityStatus":"available",
                  "images":[$imgArr]
                }
              ]
            }
          """.trimIndent()
        }
        method == "GET" && path == "/api/landlord/enquiries" -> 200 to """{"success":true,"enquiries":[]}"""
        method == "PATCH" && path == "/api/properties/prop_edit_1" -> {
          listingTitle = "Updated Title"
          200 to """{"success":true,"moderation_status":"pending_approval","message":"Listing updated and sent for approval."}"""
        }
        method == "POST" && path == "/api/properties/prop_edit_1/images" -> {
          if (failUploadNext) {
            500 to """{"error":"Simulated R2 upload glitch"}"""
          } else {
            val newIdx = serverImageCount++
            201 to """
              {
                "propertyId":"prop_edit_1",
                "uploaded":[{"id":"srv_img_$newIdx","propertyId":"prop_edit_1","imageKey":"properties/prop_edit_1/$newIdx.jpg","url":"/api/images/properties%2Fprop_edit_1%2F$newIdx.jpg","displayOrder":$newIdx}]
              }
            """.trimIndent()
          }
        }
        else -> 404 to "{}"
      }
    }

    composeTestRule.setContent {
      CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
        MyApplicationTheme {
          DwelloApp(repository = repo)
        }
      }
    }

    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("landlord_home_scroll").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_item_my_properties").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("landlord_property_card_prop_edit_1").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("landlord_dashboard_scroll")
      .performScrollToNode(hasTestTag("edit_listing_button_prop_edit_1"))
    composeTestRule.onNodeWithTag("edit_listing_button_prop_edit_1").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("edit_property_dialog").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("edit_title_input").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("edit_title_input").performTextInput("Retried House Title")

    registryOwner.nextMultiPickUris = listOf(Uri.parse("file:///tmp/added_photo.jpg"))
    composeTestRule.onNodeWithTag("edit_add_photos_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("edit_new_photos_row").fetchSemanticsNodes().isNotEmpty()
    }

    // Attempt 1: upload fails -> Edit dialog stays open with error banner AND selected new photo!
    composeTestRule.onNodeWithTag("save_listing_changes_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("edit_property_save_error").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("edit_property_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_new_photos_row").assertIsDisplayed()

    // Attempt 2: server recovers -> upload succeeds cleanly & dialog closes!
    failUploadNext = false
    composeTestRule.onNodeWithTag("save_listing_changes_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithText("Status Updated").fetchSemanticsNodes().isNotEmpty()
    }
    assertEquals(2, serverImageCount)
  }

  @Test
  fun testImageDataSourceReencodesUnsupportedFormatToJpeg() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tmpPng = File(context.cacheDir, "sample_input.png")
    val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(30, 144, 255))
    }
    ByteArrayOutputStream().use { baos ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
      tmpPng.writeBytes(baos.toByteArray())
    }

    val dataSource = AndroidContentResolverImageDataSource(context)
    // Simulate a picker URI where content resolver returns non-standard MIME (e.g. image/heic or image/bmp)
    val result = dataSource.readImageForUpload(
      photo = SelectedPhotoItem(
        uriString = Uri.fromFile(tmpPng).toString(),
        mimeType = "image/heic",
        fileName = "photo.heic"
      ),
      index = 0
    )

    assertTrue(result.isSuccess)
    val prepared = result.getOrThrow()
    assertEquals("image/jpeg", prepared.mimeType)
    assertTrue(prepared.fileName.endsWith(".jpg"))
    assertTrue(prepared.bytes.isNotEmpty())
  }
}
