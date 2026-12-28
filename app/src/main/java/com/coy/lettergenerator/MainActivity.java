void pickFiles(){
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.setType("*/*");

    i.putExtra(
        Intent.EXTRA_MIME_TYPES,
        new String[]{
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/pdf"
        }
    );

    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    i.addCategory(Intent.CATEGORY_OPENABLE);

    startActivityForResult(i, PICK_DOCX);
}


