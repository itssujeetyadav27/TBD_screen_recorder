package com.tbd.screenrecorder.ui.adapters

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import com.tbd.screenrecorder.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaAdapter(private val files: List<File>, private val isVideo: Boolean) :
    RecyclerView.Adapter<MediaAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivThumbnail: ImageView = view.findViewById(R.id.ivThumbnail)
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvDetails: TextView = view.findViewById(R.id.tvDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_media, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val file = files[position]
        holder.tvTitle.text = file.name
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(file.lastModified()))
        val sizeMb = file.length() / (1024 * 1024)
        holder.tvDetails.text = "$sizeMb MB • $dateStr"

        if (isVideo) {
            try {
                val thumb = ThumbnailUtils.createVideoThumbnail(file.absolutePath, MediaStore.Images.Thumbnails.MINI_KIND)
                if (thumb != null) {
                    holder.ivThumbnail.setImageBitmap(thumb)
                } else {
                    holder.ivThumbnail.setImageResource(android.R.drawable.ic_media_play)
                }
            } catch (e: Exception) {
                holder.ivThumbnail.setImageResource(android.R.drawable.ic_media_play)
            }
        } else {
            try {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    holder.ivThumbnail.setImageBitmap(bitmap)
                } else {
                    holder.ivThumbnail.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            } catch (e: Exception) {
                holder.ivThumbnail.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        }

        holder.itemView.setOnClickListener {
            val context = it.context
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, if (isVideo) "video/*" else "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun getItemCount() = files.size
}
