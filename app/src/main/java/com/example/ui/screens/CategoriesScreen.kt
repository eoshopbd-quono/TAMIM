package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.i18n.QuonoStrings
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.WishlistItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.UiStateBox
import com.example.ui.components.categoryIconFor
import com.example.ui.viewmodel.ProductSortOption
import com.example.ui.viewmodel.UiState

@Composable
fun CategoriesScreen(
    strings: QuonoStrings,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    wishlist: List<WishlistItem>,
    selectedCategoryId: String?,
    searchQuery: String,
    sortOption: ProductSortOption,
    onSelectCategory: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSort: (ProductSortOption) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
) {
    var showSortMenu by remember { mutableStateOf(false) }
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.navCategories,
                    style = MaterialTheme.typography.headlineSmall
                )
                Box {
                    OutlinedButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Filled.FilterList, contentDescription = null)
                        Text(
                            text = " ${if (strings.isBn) sortOption.labelBn else sortOption.labelEn}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        ProductSortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(if (strings.isBn) opt.labelBn else opt.labelEn) },
                                onClick = {
                                    onSelectSort(opt)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(strings.t("সবগুলো", "All")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { onSelectCategory(cat.id) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIconFor(cat.iconKey),
                                contentDescription = null
                            )
                        },
                        label = { Text(if (strings.isBn) cat.nameBn else cat.nameEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }

        UiStateBox(state = productsState, modifier = Modifier.weight(1f)) { products ->
            val filtered = remember(products, selectedCategoryId, searchQuery, sortOption) {
                val base = products.filter { p ->
                    val catMatch = selectedCategoryId == null || p.categoryId == selectedCategoryId
                    val queryMatch = searchQuery.isBlank() ||
                        p.titleEn.contains(searchQuery, ignoreCase = true) ||
                        p.titleBn.contains(searchQuery, ignoreCase = true) ||
                        p.categoryName.contains(searchQuery, ignoreCase = true) ||
                        p.sellerName.contains(searchQuery, ignoreCase = true)
                    val flashMatch = sortOption != ProductSortOption.FLASH_SALE || p.flashSaleFlag
                    catMatch && queryMatch && flashMatch
                }
                when (sortOption) {
                    ProductSortOption.POPULAR -> base.sortedByDescending { it.soldCount }
                    ProductSortOption.PRICE_LOW -> base.sortedBy { it.priceBdt }
                    ProductSortOption.PRICE_HIGH -> base.sortedByDescending { it.priceBdt }
                    ProductSortOption.TOP_RATED -> base.sortedByDescending { it.ratingAvg }
                    ProductSortOption.FLASH_SALE -> base.sortedByDescending { it.discountPercent }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Filled.SearchOff,
                        title = strings.t("কোনো পণ্য পাওয়া যায়নি", "No Products Found"),
                        body = strings.t("অনুগ্রহ করে অন্য ক্যাটাগরি বা কীওয়ার্ড দিয়ে খুঁজুন।", "Try another category or search keyword.")
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 165.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            strings = strings,
                            isWishlisted = product.id in wishlistIds,
                            onClick = { onOpenProduct(product.id) },
                            onToggleWishlist = { onToggleWishlist(product, product.id in wishlistIds) }
                        )
                    }
                }
            }
        }
    }
}
