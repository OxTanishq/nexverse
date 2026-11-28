package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.ImageEncodingUtils
import com.example.data.model.RankedPost
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexElectricViolet
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexRose
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    rankedPost: RankedPost,
    isLiked: Boolean,
    isBookmarked: Boolean,
    isFollowing: Boolean,
    isOwnPost: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onBookmark: () -> Unit,
    onFollow: () -> Unit,
    onAuthorClick: () -> Unit,
    onHide: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val post = rankedPost.post
    var menuExpanded by remember { mutableStateOf(false) }
    val mediaBitmap = remember(post.mediaBase64) { ImageEncodingUtils.decodeBase64ToBitmap(post.mediaBase64) }
    val formattedTime = remember(post.createdAt) {
        post.createdAt?.toDate()?.let { date ->
            SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()).format(date)
        } ?: "Just now"
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
        highlightBorder = post.aiGenerated
    ) {
        // Author header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onAuthorClick)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    name = post.authorName.ifBlank { post.authorUsername },
                    avatarBase64 = post.authorAvatar,
                    size = 42.dp,
                    isAiCharacter = post.authorType == "AI_CHARACTER",
                    verified = post.authorType == "HUMAN"
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = post.authorName.ifBlank { post.authorUsername },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = NexTextPrimary
                        )
                        if (post.authorType == "AI_CHARACTER") {
                            BadgePill("AI CHARACTER", NexCyan, Icons.Default.SmartToy)
                        }
                    }
                    Text(
                        text = "@${post.authorUsername} • $formattedTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexTextSecondary
                    )
                }
            }

            if (!isOwnPost) {
                TextButton(
                    onClick = onFollow,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFollowing) NexTextSecondary else NexCyan
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("post_more_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More post options",
                        tint = NexTextSecondary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = NexDeepSpace
                ) {
                    if (isOwnPost) {
                        DropdownMenuItem(
                            text = { Text("Edit post") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete post", color = NexError) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = NexError) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Hide from feed") },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                            onClick = { menuExpanded = false; onHide() }
                        )
                        DropdownMenuItem(
                            text = { Text("Block @${post.authorUsername}") },
                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                            onClick = { menuExpanded = false; onBlock() }
                        )
                        DropdownMenuItem(
                            text = { Text("Report post", color = NexRose) },
                            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = NexRose) },
                            onClick = { menuExpanded = false; onReport() }
                        )
                    }
                }
            }
        }

        // Transparent labels: AI-generated & Explainable Recommendation Signal
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (post.aiGenerated) {
                BadgePill(
                    text = "AI-GENERATED${if (post.aiModel.isNotBlank()) " • ${post.aiModel}" else ""}",
                    accentColor = NexElectricViolet,
                    icon = Icons.Default.AutoAwesome
                )
            }
            if (post.postType == "VIDEO_CONCEPT") {
                BadgePill("VIDEO CONCEPT", NexCyan, Icons.Default.PlayCircle)
            }
            BadgePill(rankedPost.reasonLabel, NexTextSecondary)
        }

        // Post caption
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = post.caption,
            style = MaterialTheme.typography.bodyLarge,
            color = NexTextPrimary
        )

        if (post.hashtags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                post.hashtags.forEach { tag ->
                    Text(
                        text = "#${tag.removePrefix("#")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexCyan
                    )
                }
            }
        }

        // Media or 3D Interactive Showcase
        if (post.postType == "SHOWCASE_3D") {
            Spacer(modifier = Modifier.height(12.dp))
            Interactive3DOrbitalPreview(
                objectName = post.aiPrompt.ifBlank { "Orbital Showcase" }.take(28),
                geometryStyle = "Interactive Mesh"
            )
        } else if (mediaBitmap != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                bitmap = mediaBitmap.asImageBitmap(),
                contentDescription = post.altText.ifBlank { "Post media by ${post.authorName}" },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 300.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, NexBorderSubtle, RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
        }

        if (post.altText.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ALT: ${post.altText}",
                style = MaterialTheme.typography.bodySmall,
                color = NexTextSecondary
            )
        }

        // Action row
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.testTag("like_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike post" else "Like post",
                        tint = if (isLiked) NexRose else NexTextSecondary
                    )
                }
                Text(
                    text = post.likesCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = NexTextSecondary
                )

                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onComment,
                    modifier = Modifier.testTag("comment_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = NexTextSecondary
                    )
                }
                Text(
                    text = post.commentsCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = NexTextSecondary
                )

                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share post",
                        tint = NexTextSecondary
                    )
                }
                Text(
                    text = post.sharesCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = NexTextSecondary
                )
            }

            IconButton(
                onClick = onBookmark,
                modifier = Modifier.testTag("bookmark_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save bookmark",
                    tint = if (isBookmarked) NexPurple else NexTextSecondary
                )
            }
        }
    }
}
