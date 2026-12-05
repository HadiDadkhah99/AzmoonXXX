package com.foc.exam.driver.ui.fragment;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.HandbookStorage;
import com.foc.exam.driver.databinding.FragmentPdfReaderBinding;
import com.foc.exam.driver.ui.HandbookDownloadHelper;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.util.PersianFormat;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PdfReaderFragment extends Fragment {
    private FragmentPdfReaderBinding binding;
    private ParcelFileDescriptor fileDescriptor;
    private PdfRenderer pdfRenderer;
    private ExecutorService renderExecutor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private LruCache<Integer, Bitmap> pageCache;
    private LinearLayoutManager layoutManager;
    private int pageCount = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPdfReaderBinding.inflate(inflater, container, false);
        EdgeToEdgeHelper.applyInsets(
                binding.pdfReaderRoot,
                binding.pdfTopBarContainer,
                binding.rvPdfPages
        );

        binding.btnPdfBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        binding.btnPdfRedownload.setOnClickListener(v -> {
            if (!(requireActivity() instanceof MainActivity)) return;
            MainActivity activity = (MainActivity) requireActivity();
            HandbookStorage.deletePdf(activity);
            HandbookDownloadHelper.showDownloadDialog(
                    activity,
                    () -> activity.getSharedViewModel().refreshFromHistory(),
                    this::openPdf
            );
        });

        int cacheKb = 24 * 1024;
        pageCache = new LruCache<Integer, Bitmap>(cacheKb) {
            @Override
            protected int sizeOf(@NonNull Integer key, @NonNull Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
        renderExecutor = Executors.newSingleThreadExecutor();
        openPdf();
        return binding.getRoot();
    }

    private void openPdf() {
        if (binding == null || !isAdded()) return;
        closeRenderer();

        File pdfFile = HandbookStorage.getPdfFile(requireContext());
        if (!HandbookStorage.isDownloaded(requireContext())) {
            showErrorState();
            return;
        }

        try {
            fileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
            pdfRenderer = new PdfRenderer(fileDescriptor);
            pageCount = pdfRenderer.getPageCount();
            if (pageCount <= 0) {
                showErrorState();
                return;
            }
        } catch (Exception e) {
            closeRenderer();
            showErrorState();
            return;
        }

        binding.pdfErrorBox.setVisibility(View.GONE);
        binding.pdfZoomContainer.setVisibility(View.VISIBLE);

        layoutManager = new LinearLayoutManager(requireContext());
        binding.rvPdfPages.setLayoutManager(layoutManager);
        binding.rvPdfPages.setAdapter(new PdfPagesAdapter());

        int savedPage = Math.min(pageCount - 1, HandbookStorage.getLastPage(requireContext()));
        if (savedPage > 0) {
            layoutManager.scrollToPositionWithOffset(savedPage, 0);
        }
        updatePageIndicator(savedPage);

        binding.rvPdfPages.clearOnScrollListeners();
        binding.rvPdfPages.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (layoutManager == null) return;
                int pos = layoutManager.findFirstVisibleItemPosition();
                if (pos >= 0 && pos < pageCount) {
                    updatePageIndicator(pos);
                    HandbookStorage.setLastPage(requireContext(), pos);
                }
            }
        });
    }

    private void showErrorState() {
        if (binding == null) return;
        binding.pdfZoomContainer.setVisibility(View.GONE);
        binding.pdfErrorBox.setVisibility(View.VISIBLE);
        binding.tvPdfPageIndicator.setText("");
    }

    private void updatePageIndicator(int zeroBasedIndex) {
        if (binding == null || pageCount <= 0) return;
        binding.tvPdfPageIndicator.setText(getString(
                R.string.pdf_reader_page_fmt,
                PersianFormat.toFa(zeroBasedIndex + 1),
                PersianFormat.toFa(pageCount)
        ));
    }

    private void closeRenderer() {
        if (pdfRenderer != null) {
            try {
                pdfRenderer.close();
            } catch (Exception ignored) {
            }
            pdfRenderer = null;
        }
        if (fileDescriptor != null) {
            try {
                fileDescriptor.close();
            } catch (Exception ignored) {
            }
            fileDescriptor = null;
        }
        if (pageCache != null) {
            pageCache.evictAll();
        }
    }

    @Override
    public void onDestroyView() {
        if (renderExecutor != null) {
            renderExecutor.shutdownNow();
            renderExecutor = null;
        }
        closeRenderer();
        binding = null;
        super.onDestroyView();
    }

    private class PdfPagesAdapter extends RecyclerView.Adapter<PdfPagesAdapter.PageViewHolder> {
        private final int targetWidth;

        PdfPagesAdapter() {
            int screenW = requireContext().getResources().getDisplayMetrics().widthPixels;
            this.targetWidth = Math.max(720, Math.min(1500, Math.round(screenW * 1.4f)));
        }

        @NonNull
        @Override
        public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pdf_page, parent, false);
            return new PageViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
            holder.boundPage = position;
            Bitmap cached = pageCache != null ? pageCache.get(position) : null;
            if (cached != null && !cached.isRecycled()) {
                holder.imageView.setImageBitmap(cached);
                return;
            }
            holder.imageView.setImageDrawable(null);
            holder.imageView.setMinimumHeight(Math.round(targetWidth * 0.9f));

            final ExecutorService exec = renderExecutor;
            if (exec == null || exec.isShutdown()) return;

            exec.execute(() -> {
                Bitmap rendered = renderPageBitmap(position, targetWidth);
                if (rendered == null) return;
                if (pageCache != null) {
                    pageCache.put(position, rendered);
                }
                mainHandler.post(() -> {
                    if (binding != null && holder.boundPage == position && !rendered.isRecycled()) {
                        holder.imageView.setMinimumHeight(0);
                        holder.imageView.setImageBitmap(rendered);
                    }
                });
            });
        }

        @Override
        public int getItemCount() {
            return pageCount;
        }

        private Bitmap renderPageBitmap(int pageIndex, int renderWidth) {
            PdfRenderer renderer = pdfRenderer;
            if (renderer == null || pageIndex < 0 || pageIndex >= pageCount) return null;
            try (PdfRenderer.Page page = renderer.openPage(pageIndex)) {
                int w = Math.max(1, renderWidth);
                int h = Math.max(1, Math.round((page.getHeight() * (float) w) / Math.max(1, page.getWidth())));
                Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                canvas.drawColor(Color.WHITE);
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return bmp;
            } catch (Throwable t) {
                return null;
            }
        }

        class PageViewHolder extends RecyclerView.ViewHolder {
            final ImageView imageView;
            int boundPage = -1;

            PageViewHolder(@NonNull View itemView) {
                super(itemView);
                this.imageView = itemView.findViewById(R.id.ivPdfPage);
            }
        }
    }
}
