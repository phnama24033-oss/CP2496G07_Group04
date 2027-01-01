(function () {
    "use strict";

    function setStatus(root, message, isError) {
        var status = root.querySelector("[data-promo-status]");
        status.textContent = message;
        status.classList.toggle("is-error", Boolean(isError));
    }

    function loadImage(element) {
        return new Promise(function (resolve, reject) {
            var image = new Image();
            image.onload = function () { resolve(image); };
            image.onerror = function () {
                reject(new Error("Không tải được một ảnh trong danh sách."));
            };
            image.src = element.currentSrc || element.src;
        });
    }

    function drawSlide(context, canvas, image, title, caption, index, total) {
        var scale = Math.max(canvas.width / image.width,
                canvas.height / image.height);
        var width = image.width * scale;
        var height = image.height * scale;
        context.fillStyle = "#0b2932";
        context.fillRect(0, 0, canvas.width, canvas.height);
        context.drawImage(image, (canvas.width - width) / 2,
                (canvas.height - height) / 2, width, height);
        var gradient = context.createLinearGradient(0, canvas.height * 0.62,
                0, canvas.height);
        gradient.addColorStop(0, "rgba(0,0,0,0)");
        gradient.addColorStop(1, "rgba(0,0,0,.78)");
        context.fillStyle = gradient;
        context.fillRect(0, canvas.height * 0.55,
                canvas.width, canvas.height * 0.45);
        context.fillStyle = "#ffffff";
        context.font = "700 38px Arial, sans-serif";
        context.textAlign = "left";
        context.textBaseline = "bottom";
        context.fillText(title.slice(0, 60), 56, canvas.height - 108,
                canvas.width - 112);
        context.font = "500 22px Arial, sans-serif";
        context.fillStyle = "rgba(255,255,255,.9)";
        context.fillText((caption || "").slice(0, 110), 56,
                canvas.height - 68, canvas.width - 112);
        context.font = "600 18px Arial, sans-serif";
        context.fillText("TRAVELVIE  ·  " + (index + 1) + "/" + total,
                56, canvas.height - 34);
    }

    async function recordSlides(images, title, captions) {
        var canvas = document.createElement("canvas");
        canvas.width = 1280;
        canvas.height = 720;
        var context = canvas.getContext("2d");
        var loaded = await Promise.all(images.map(loadImage));
        var mimeType = MediaRecorder.isTypeSupported(
                "video/webm;codecs=vp8")
                ? "video/webm;codecs=vp8" : "video/webm";
        var stream = canvas.captureStream(25);
        var recorder = new MediaRecorder(stream, {
            mimeType: mimeType,
            videoBitsPerSecond: 1200000
        });
        var chunks = [];
        recorder.addEventListener("dataavailable", function (event) {
            if (event.data && event.data.size > 0) chunks.push(event.data);
        });
        var stopped = new Promise(function (resolve, reject) {
            recorder.addEventListener("stop", resolve, { once: true });
            recorder.addEventListener("error", function () {
                reject(new Error("Trình duyệt không thể dựng video."));
            }, { once: true });
        });
        var currentIndex = 0;
        var slideStartedAt = Date.now();
        var timer = null;
        drawSlide(context, canvas, loaded[0], title, captions[0],
                0, loaded.length);
        try {
            recorder.start(250);
            timer = window.setInterval(function () {
                var elapsed = Date.now() - slideStartedAt;
                if (elapsed >= 2500 && currentIndex < loaded.length - 1) {
                    currentIndex += 1;
                    slideStartedAt = Date.now();
                    drawSlide(context, canvas, loaded[currentIndex], title,
                            captions[currentIndex], currentIndex, loaded.length);
                } else if (currentIndex === loaded.length - 1
                        && elapsed >= 2500
                        && recorder.state === "recording") {
                    recorder.stop();
                }
            }, 40);
            await stopped;
        } finally {
            if (timer !== null) window.clearInterval(timer);
            if (recorder.state === "recording") recorder.stop();
            stream.getTracks().forEach(function (track) { track.stop(); });
        }
        return new Blob(chunks, { type: "video/webm" });
    }

    async function generate(root) {
        if (!root || !window.MediaRecorder
                || !HTMLCanvasElement.prototype.captureStream) {
            if (root) setStatus(root,
                    "Trình duyệt này chưa hỗ trợ tạo video WebM.", true);
            return;
        }
        var editor = root.closest(".article-editor");
        var imageElements = editor
                ? Array.from(editor.querySelectorAll(".article-thumb-img"))
                : [];
        if (imageElements.length === 0) {
            setStatus(root, "Hãy tải ít nhất một ảnh lên trước.", true);
            return;
        }
        if (imageElements.length > 12) {
            setStatus(root,
                    "Video hỗ trợ tối đa 12 ảnh. Hãy gỡ bớt ảnh trước.", true);
            return;
        }
        var button = root.querySelector("[data-generate-video]");
        var hidden = document.querySelector(
                ".article-promo-video-name");
        var player = root.querySelector("[data-promo-player]");
        var titleInput = document.getElementById("articleForm:title");
        var title = titleInput && titleInput.value.trim()
                ? titleInput.value.trim() : "Khám phá cùng TravelVie";
        var captions = Array.from(editor.querySelectorAll(
                ".article-promo-image-caption")).map(function (input) {
            return input.value.trim();
        });
        button.disabled = true;
        setStatus(root, "Đang dựng video trên trình duyệt…", false);
        try {
            var blob = await recordSlides(imageElements, title, captions);
            if (blob.size > 25 * 1024 * 1024) {
                throw new Error("Video vượt quá giới hạn 25 MB.");
            }
            setStatus(root, "Đang lưu video…", false);
            var formData = new FormData();
            formData.append("file", blob, "travelvie-promo.webm");
            var response = await fetch(root.dataset.contextPath
                    + "/article-video", {
                method: "POST",
                body: formData,
                credentials: "same-origin"
            });
            if (!response.ok) {
                throw new Error(response.status === 403
                        ? "Phiên đăng nhập hết hạn hoặc không đủ quyền."
                        : "Không lưu được video. Vui lòng thử lại.");
            }
            var fileName = (await response.text()).trim();
            if (!/^[0-9a-fA-F-]{36}\.webm$/.test(fileName)) {
                throw new Error("Máy chủ trả về tên video không hợp lệ.");
            }
            hidden.value = fileName;
            player.src = root.dataset.contextPath
                    + "/article-video?file=" + encodeURIComponent(fileName);
            player.style.display = "block";
            player.load();
            setStatus(root,
                    "Đã tạo video. Lưu bản nháp để đính kèm video vào bài.",
                    false);
        } catch (error) {
            setStatus(root, error.message || "Không thể tạo video.", true);
        } finally {
            button.disabled = false;
        }
    }

    window.articlePromoVideo = { generate: generate };
}());
