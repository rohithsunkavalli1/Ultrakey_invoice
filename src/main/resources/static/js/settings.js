document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("settingsForm");
    if (!form) return;

    const editButton = document.getElementById("editSettings");
    const cancelButton = document.getElementById("cancelSettings");
    const actions = document.getElementById("settingsActions");
    const mode = document.getElementById("settingsMode");

    const fields = Array.from(
        form.querySelectorAll("input:not([type=hidden]), textarea, select")
    );

    const original = fields.map(field => ({
        value: field.value,
        checked: field.checked
    }));

    let editing = false;
    let submitting = false;

    function isDirty() {
        return fields.some((field, index) =>
            field.value !== original[index].value ||
            field.checked !== original[index].checked
        );
    }

    function setEditing(enabled) {
        editing = enabled;

        fields.forEach(field => {
            field.disabled = !enabled;
        });

        actions.hidden = !enabled;
        editButton.hidden = enabled;
        mode.textContent = enabled ? "Editing settings" : "View mode";
    }

    editButton.addEventListener("click", () => {
        setEditing(true);
    });

    cancelButton.addEventListener("click", () => {
        if (isDirty() && !confirm("Discard unsaved changes?")) {
            return;
        }

        fields.forEach((field, index) => {
            field.value = original[index].value;
            field.checked = original[index].checked;
        });

        setEditing(false);
    });

    form.addEventListener("submit", event => {
        if (!editing || submitting) {
            event.preventDefault();
            return;
        }

        submitting = true;

        form.querySelectorAll("button[type=submit]")
            .forEach(button => {
                button.disabled = true;
                button.textContent = "Saving...";
            });
    });

    window.addEventListener("beforeunload", event => {
        if (editing && isDirty() && !submitting) {
            event.preventDefault();
            event.returnValue = "";
        }
    });

    const hasErrors = form.querySelector(".error-notice") !== null;
    setEditing(hasErrors);
});