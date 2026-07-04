package com.tvbox.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ChannelAdapter(
    private var channels: List<Channel>,
    private val onClick: (Channel) -> Unit
) : RecyclerView.Adapter<ChannelAdapter.Holder>() {

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.channelName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_channel, parent, false)

        return Holder(view)
    }

    override fun getItemCount() = channels.size

    override fun onBindViewHolder(holder: Holder, position: Int) {

        val channel = channels[position]

        holder.name.text = channel.name

        val isTv = holder.itemView.context.packageManager
            .hasSystemFeature("android.software.leanback")

        holder.itemView.isFocusable = isTv
        holder.itemView.isFocusableInTouchMode = isTv

        holder.itemView.setOnClickListener {
            onClick(channel)
        }
    }

    fun update(list: List<Channel>) {
        channels = list
        notifyDataSetChanged()
    }
}