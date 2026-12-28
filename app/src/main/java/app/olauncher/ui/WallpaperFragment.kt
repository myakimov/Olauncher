package app.olauncher.ui

import android.graphics.Bitmap
import android.os.Bundle
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.databinding.FragmentWallpaperBinding
import app.olauncher.helper.OlDialog
import app.olauncher.helper.createDialog
import app.olauncher.helper.getAllWallpapers
import app.olauncher.helper.getBitmapFromURL
import app.olauncher.helper.getWallpaperType
import app.olauncher.helper.showToast
import app.olauncher.helper.wallpaperPreviewUrl
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A grid of all the daily wallpapers for the current theme, to pick one that stays. */
class WallpaperFragment : BaseFragment() {

    private var _binding: FragmentWallpaperBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private var dialog: OlDialog? = null

    private val previews = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWallpaperBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.list.layoutManager = GridLayoutManager(requireContext(), 3)
        viewLifecycleOwner.lifecycleScope.launch {
            val urls = getAllWallpapers(getWallpaperType(requireContext(), Prefs(requireContext()).appTheme))
            binding.status.isVisible = urls.isEmpty()
            binding.status.setText(R.string.unable_to_load_wallpapers)
            binding.list.adapter = Adapter(urls)
        }
    }

    override fun onDestroyView() {
        dialog?.dismiss()
        dialog = null
        super.onDestroyView()
        _binding = null
    }

    private fun confirm(url: String) {
        dialog?.dismiss()
        dialog = requireContext().createDialog(
            title = R.string.wallpaper,
            action = R.string.set_wallpaper,
            message = R.string.choose_wallpaper_message,
            onAction = {
                viewModel.chooseWallpaper(url)
                requireContext().showToast(R.string.your_wallpaper_will_update_shortly)
                findNavController().popBackStack()
            },
        ).also { it.showRespectingStatusBar() }
    }

    private class Holder(val image: ImageView) : RecyclerView.ViewHolder(image) {
        var loading: Job? = null
    }

    private inner class Adapter(private val urls: List<String>) : RecyclerView.Adapter<Holder>() {

        override fun getItemCount() = urls.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(layoutInflater.inflate(R.layout.adapter_wallpaper, parent, false) as ImageView)

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val url = urls[position]
            holder.image.contentDescription = getString(R.string.wallpaper_number, position + 1)
            holder.image.setOnClickListener { confirm(url) }
            holder.loading?.cancel()
            holder.image.setImageBitmap(previews.get(url))
            if (previews.get(url) != null) return
            holder.loading = viewLifecycleOwner.lifecycleScope.launch {
                val previewUrl = wallpaperPreviewUrl(url)
                // Hosts that can't resize send the full image, so shrink it while decoding
                val preview = getBitmapFromURL(previewUrl, if (previewUrl == url) 4 else 1) ?: return@launch
                previews.put(url, preview)
                holder.image.setImageBitmap(preview)
            }
        }

        override fun onViewRecycled(holder: Holder) {
            holder.loading?.cancel()
            holder.image.setImageBitmap(null)
        }
    }
}
