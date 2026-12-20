package com.laporsampah.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.laporsampah.app.R;
import com.laporsampah.app.data.Laporan;
import com.laporsampah.app.util.ImageLoader;
import com.laporsampah.app.util.StatusUtil;

import java.util.ArrayList;
import java.util.List;

public class LaporanAdapter extends RecyclerView.Adapter<LaporanAdapter.VH> {

    public interface OnItemClick {
        void onClick(Laporan laporan);
    }

    private final List<Laporan> items = new ArrayList<>();
    private final OnItemClick listener;

    public LaporanAdapter(OnItemClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Laporan> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_laporan, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Laporan l = items.get(position);
        h.tvJudul.setText(l.judul);
        h.tvPelapor.setText("Pelapor: " + l.namaPelapor);
        h.tvAlamat.setText(l.alamat.isEmpty() ? "Alamat belum diisi" : l.alamat);
        h.tvTanggal.setText(l.createdAt);
        StatusUtil.applyBadge(h.tvStatus, l.status);
        ImageLoader.load(h.ivFoto, l.fotoUrl, 200);
        h.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onClick(l);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivFoto;
        final TextView tvJudul;
        final TextView tvPelapor;
        final TextView tvAlamat;
        final TextView tvStatus;
        final TextView tvTanggal;

        VH(@NonNull View itemView) {
            super(itemView);
            ivFoto = itemView.findViewById(R.id.iv_foto);
            tvJudul = itemView.findViewById(R.id.tv_judul);
            tvPelapor = itemView.findViewById(R.id.tv_pelapor);
            tvAlamat = itemView.findViewById(R.id.tv_alamat);
            tvStatus = itemView.findViewById(R.id.tv_status);
            tvTanggal = itemView.findViewById(R.id.tv_tanggal);
        }
    }
}
