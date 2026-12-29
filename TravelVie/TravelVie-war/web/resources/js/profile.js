document.addEventListener("change", function (event) {
    const input = event.target;
    if (!(input instanceof HTMLInputElement)
            || input.type !== "file"
            || !input.matches('[id$="avatarUpload_input"]')
            || !input.files
            || !input.files[0]) {
        return;
    }

    const file = input.files[0];
    const display = document.getElementById("profileForm:avatarDisplay");
    if (!display) {
        return;
    }

    const reader = new FileReader();
    reader.onload = function () {
        const image = document.createElement("img");
        image.id = "profileForm:avatarPreview";
        image.alt = display.getAttribute("title") || "Profile picture";
        image.src = reader.result;
        display.replaceChildren(image);
    };
    reader.readAsDataURL(file);
});
