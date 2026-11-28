package com.woodimension.app.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.EmojiObjects
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Nature
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.ProductCategory

val ProductCategory.icon: ImageVector
    get() = when (this) {
        ProductCategory.Keychain -> Icons.Rounded.VpnKey
        ProductCategory.Bookmark -> Icons.Rounded.Bookmark
        ProductCategory.GamingDecor -> Icons.Rounded.SportsEsports
        ProductCategory.PhoneStand -> Icons.Rounded.PhoneAndroid
        ProductCategory.MiniSign -> Icons.Rounded.Store
        ProductCategory.WallArt -> Icons.Rounded.Layers
        ProductCategory.NameStand -> Icons.Rounded.TextFields
        ProductCategory.Coaster -> Icons.Rounded.LocalCafe
        ProductCategory.PhotoFrame -> Icons.Rounded.Photo
        ProductCategory.ModelKit -> Icons.Rounded.Extension
        ProductCategory.DeskOrganiser -> Icons.Rounded.Widgets
        ProductCategory.ChristmasOrnament -> Icons.Rounded.AcUnit
    }

val AchievementId.icon: ImageVector
    get() = when (this) {
        AchievementId.FirstCreation -> Icons.Rounded.EmojiEvents
        AchievementId.CreativeMind -> Icons.Rounded.EmojiObjects
        AchievementId.WoodExplorer -> Icons.Rounded.Nature
        AchievementId.Designer -> Icons.Rounded.Brush
        AchievementId.WoodGuardian -> Icons.Rounded.Spa
        AchievementId.Curator -> Icons.Rounded.ViewModule
        AchievementId.ConceptToReality -> Icons.Rounded.Handyman
        AchievementId.MaterialExplorer -> Icons.Rounded.Forest
        AchievementId.PersonalTouch -> Icons.Rounded.Favorite
        AchievementId.CollectionComplete -> Icons.Rounded.CollectionsBookmark
        AchievementId.EarlyExplorer -> Icons.Rounded.Science
        AchievementId.WoodCareExpert -> Icons.Rounded.WaterDrop
    }
