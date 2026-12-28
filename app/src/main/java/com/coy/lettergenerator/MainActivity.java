package com.coy.lettergenerator;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.Color;
import android.widget.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import org.xmlpull.v1.XmlPullParser;
import android.util.Xml;

public class MainActivity extends Activity {
    static final int PICK_DOCX=10, SAVE_DOCX=11, SAVE_PDF=12;
    LinearLayout root, libraryBox;
    EditText coy,date,cno,fileCode,ref,shortData,output,ollamaUrl,model;
    CheckBox useAI;
    TextView status;
    ArrayList<String> referenceTexts=new ArrayList<>(), referenceNames=new ArrayList<>();
    String pendingLetter="";
    final int blue=Color.rgb(36,87,166), ink=Color.rgb(35,43,55);

    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density);}
    TextView label(String s){ TextView t=new TextView(this); t.setText(s); t.setTextColor(ink); t.setTextSize(14); t.setTypeface(null,Typeface.BOLD); t.setPadding(0,dp(9),0,dp(4)); return t;}
    EditText edit(String hint, int lines){
        EditText e=new EditText(this); e.setHint(hint); e.setTextSize(14); e.setTextColor(ink);
        e.setPadding(dp(10),dp(8),dp(10),dp(8)); e.setMinLines(lines); e.setGravity(Gravity.TOP|Gravity.START);
        e.setBackgroundTintList(ColorStateList.valueOf(Color.LTGRAY)); return e;
    }
    Button btn(String text, Runnable r){
        Button b=new Button(this); b.setText(text); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(blue)); b.setOnClickListener(v->r.run()); return b;
    }
    void space(LinearLayout box,int h){ View v=new View(this); box.addView(v,new LinearLayout.LayoutParams(1,dp(h))); }
    @Override public void onCreate(Bundle b){
        super.onCreate(b); getWindow().setStatusBarColor(Color.rgb(243,245,248)); getWindow().setNavigationBarColor(Color.rgb(243,245,248));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView scroll=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(12),dp(16),dp(20)); root.setBackgroundColor(Color.rgb(243,245,248)); scroll.addView(root); setContentView(scroll);
        TextView title=label("✉ Coy Letter Generator – Advanced"); title.setTextSize(21); root.addView(title);
        TextView sub=new TextView(this); sub.setText("పాత .doc / .docx / PDF Letters Upload చేయండి • Short Data ఇవ్వండి • Full Letter తయారు చేయండి"); sub.setTextColor(Color.DKGRAY); root.addView(sub);
        space(root,8);
        root.addView(label("Reference Letter Library"));
        root.addView(btn("＋ Upload Word (.doc / .docx) & PDF Files",()->pickFiles()));
        libraryBox=new LinearLayout(this); libraryBox.setOrientation(LinearLayout.VERTICAL); root.addView(libraryBox);
        space(root,6);
        root.addView(label("Letter Details"));
        addField("Coy", "‘F’ Coy"); coy=lastEdit;
        addField("Date", new java.text.SimpleDateFormat("dd.MM.yyyy",Locale.US).format(new Date())); date=lastEdit;
        addField("C. No.", ""); cno=lastEdit;
        addField("File Code", ""); fileCode=lastEdit;
        addField("Ref", ""); ref=lastEdit;
        root.addView(label("Short Data / Instructions (names, dates, amounts, facts, action required)"));
        shortData=edit("ఉదా: HC Ramesh transferred from F Coy to A Coy on 28-12-2026. Relieving order issued.",5); root.addView(shortData);
        space(root,6);
        useAI=new CheckBox(this); useAI.setText("Use Local AI (Ollama) if installed"); useAI.setChecked(true); useAI.setTextColor(ink); root.addView(useAI);
        root.addView(label("Ollama URL (same Wi-Fi network)"));
        ollamaUrl=edit("http://192.168.0.225:11434",1); ollamaUrl.setText("http://192.168.0.225:11434"); root.addView(ollamaUrl);
        root.addView(label("AI Model")); model=edit("llama3.2",1); model.setText("llama3.2"); root.addView(model);
        space(root,8); root.addView(btn("Generate Full Letter",()->generate()));
        root.addView(label("Generated Letter (editable)"));
        output=edit("Generated letter will appear here. You can edit it.",14); output.setTextSize(15); root.addView(output,new LinearLayout.LayoutParams(-1,dp(380)));
        space(root,8);
        root.addView(btn("Save as Word (.docx)",()->saveWord()));
        space(root,4);
        root.addView(btn("Save as PDF (.pdf)",()->savePdf()));
        space(root,4);
        root.addView(btn("Share / Copy Letter Text",()->shareText()));
        space(root,4);
        root.addView(btn("Clear Letter",()->output.setText("")));
        status=new TextView(this); status.setTextColor(Color.DKGRAY); status.setTextSize(12); status.setPadding(0,dp(12),0,0); root.addView(status); setStatus("Ready. Upload .doc, .docx or text-based PDF reference letters.");
        refreshLibrary();
    }
    EditText lastEdit;
    void addField(String name,String value){
        root.addView(label(name)); EditText e=edit(name,1); e.setText(value); root.addView(e); lastEdit=e;
    }
    void pickFiles(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*");\n        i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/msword","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/pdf"});
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_DOCX);
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data); if(res!=RESULT_OK||data==null)return;
        if(req==PICK_DOCX){
            ArrayList<Uri> uris=new ArrayList<>();
            if(data.getClipData()!=null){for(int n=0;n<data.getClipData().getItemCount();n++) uris.add(data.getClipData().getItemAt(n).getUri());}
            else if(data.getData()!=null) uris.add(data.getData());
            int count=0;
            for(Uri u:uris){try{
                String name=getName(u); String text=readDocx(u);
                if(text.trim().isEmpty()) continue;
                referenceNames.add(name); referenceTexts.add(text); count++;
            }catch(Exception e){Toast.makeText(this,"Could not read "+getName(u)+": "+e.getMessage(),Toast.LENGTH_LONG).show();}}
            refreshLibrary(); setStatus(count+" reference file(s) uploaded and indexed in app memory.");
        } else if(req==SAVE_DOCX && data.getData()!=null){
            try{writeDocx(data.getData(),pendingLetter); setStatus("Word document saved."); Toast.makeText(this,"Word file saved",Toast.LENGTH_SHORT).show();}
            catch(Exception e){setStatus("Save failed: "+e.getMessage());}
        }
    }
    String getName(Uri uri){
        String name="Reference.docx";
        try(Cursor c=getContentResolver().query(uri,null,null,null,null)){
            if(c!=null&&c.moveToFirst()){int ix=c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if(ix>=0)name=c.getString(ix);}
        }catch(Exception ignored){}
        return name;
    }
    String readReferenceFile(Uri uri,String name)throws Exception{
        String lower=name.toLowerCase(Locale.ROOT);
        if(lower.endsWith(".docx")) return readDocx(uri);
        if(lower.endsWith(".doc")){
            try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null) throw new IOException("Cannot open selected DOC file");
                HWPFDocument doc=new HWPFDocument(in);
                try(WordExtractor extractor=new WordExtractor(doc)){ return extractor.getText(); }
                finally{ doc.close(); }
            }
        }
        if(lower.endsWith(".pdf")){
            PDFBoxResourceLoader.init(getApplicationContext());
            try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null) throw new IOException("Cannot open selected PDF file");
                PDDocument doc=PDDocument.load(in);
                try{return new PDFTextStripper().getText(doc);}
                finally{doc.close();}
            }
        }
        throw new IOException("Unsupported file. Select .doc, .docx or .pdf");
    }
    String readDocx(Uri uri)throws Exception{
        // Android's built-in DOM parser does not support every Apache XML feature.
        // Use Android's XmlPullParser instead; it safely reads normal DOCX WordprocessingML.
        StringBuilder out=new StringBuilder();
        InputStream raw=getContentResolver().openInputStream(uri);
        if(raw==null) throw new IOException("Cannot open selected file");
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(raw))){
            ZipEntry entry; boolean found=false;
            while((entry=zip.getNextEntry())!=null){
                if("word/document.xml".equals(entry.getName())){
                    found=true;
                    XmlPullParser parser=Xml.newPullParser();
                    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);
                    parser.setInput(zip,"UTF-8");
                    int event;
                    boolean inText=false;
                    while((event=parser.next())!=XmlPullParser.END_DOCUMENT){
                        if(event==XmlPullParser.START_TAG){
                            String tag=parser.getName();
                            if("t".equals(tag)) inText=true;
                            else if("tab".equals(tag)) out.append('\t');
                            else if("br".equals(tag)||"cr".equals(tag)) out.append('\n');
                        } else if(event==XmlPullParser.TEXT && inText){
                            out.append(parser.getText());
                        } else if(event==XmlPullParser.END_TAG){
                            String tag=parser.getName();
                            if("t".equals(tag)) inText=false;
                            else if("p".equals(tag)) out.append('\n');
                        }
                    }
                    break;
                }
            }
            if(!found) throw new IOException("This file is not a valid DOCX (word/document.xml not found)");
        }
        return out.toString().trim();
    }
    void refreshLibrary(){
        if(libraryBox==null)return; libraryBox.removeAllViews();
        if(referenceNames.isEmpty()){TextView t=new TextView(this);t.setText("No reference files uploaded yet.");t.setTextColor(Color.GRAY);libraryBox.addView(t);}
        for(int i=0;i<referenceNames.size();i++){TextView t=new TextView(this);t.setText("• "+referenceNames.get(i));t.setTextColor(ink);t.setPadding(dp(4),dp(5),0,dp(5));libraryBox.addView(t);}
        if(!referenceNames.isEmpty()) libraryBox.addView(btn("Clear uploaded references",()->{referenceNames.clear();referenceTexts.clear();refreshLibrary();}));
    }
    String offlineDraft(String shortText,List<Integer> matches){
        String subject="Regarding";
        for(String line:shortText.split("\\n")) if(line.toLowerCase().startsWith("subject:")||line.toLowerCase().startsWith("sub:")){subject=line.substring(line.indexOf(':')+1).trim();break;}
        if(subject.equals("Regarding")){String[] ls=shortText.split("\\n");if(ls.length>0&&!ls[0].trim().isEmpty())subject=ls[0].trim();}
        StringBuilder b=new StringBuilder();
        b.append("C. No. ").append(blank(cno.getText().toString())).append("\n\nTo\nThe Commandant,\n8th Bn. TGSP,\nKondapur, Ranga Reddy Dist.\n\n");
        b.append("                         Office of the Officer Commanding,\n                         ").append(coy.getText()).append(", 8th Bn. TGSP,\n                         Kondapur, R.R. Dist.\n                         Date: ").append(date.getText()).append("\n");
        if(!fileCode.getText().toString().trim().isEmpty())b.append("File Code: ").append(fileCode.getText()).append("\n");
        b.append("E-Office Inward No. __________________\n\n//Through Proper Channel//\n\nSir,\n\n");
        b.append("Sub: - ").append(coy.getText()).append(" - ").append(subject).append(" - Regarding.\n\n");
        b.append("Ref: - ").append(ref.getText().toString().trim().isEmpty()?"Nil":ref.getText()).append(".\n\n@ @ @\n\n");
        b.append("It is submitted that the following details are brought to your kind notice:\n\n").append(shortText).append("\n\n");
        b.append("In view of the above, it is requested that necessary action may kindly be taken as deemed fit.\n\n");
        b.append("Submitted for favour of perusal and necessary orders please.\n\nYours faithfully,\n\nOfficer Commanding,\n").append(coy.getText()).append(", 8th Bn. TGSP.");
        return b.toString();
    }
    ArrayList<Integer> matchRefs(String q){
        ArrayList<Integer> idx=new ArrayList<>(); String[] terms=q.toLowerCase().split("[^a-z0-9]+");
        int[] scores=new int[referenceTexts.size()];
        for(int i=0;i<referenceTexts.size();i++){String text=referenceTexts.get(i).toLowerCase();for(String w:terms)if(w.length()>2&&text.contains(w))scores[i]++;}
        for(int k=0;k<3;k++){int best=-1,score=0;for(int i=0;i<scores.length;i++)if(scores[i]>score&&!idx.contains(i)){best=i;score=scores[i];}if(best>=0)idx.add(best);}
        return idx;
    }
    void generate(){
        String shortText=shortData.getText().toString().trim(); if(shortText.isEmpty()){Toast.makeText(this,"Enter short data first",Toast.LENGTH_SHORT).show();return;}
        ArrayList<Integer> matches=matchRefs(shortText); String draft=offlineDraft(shortText,matches);
        if(useAI.isChecked()){
            setStatus("Trying Local AI…");
            final String base=draft; new Thread(()->{
                try{
                    StringBuilder refsText=new StringBuilder();
                    for(int i:matches)refsText.append("\nREFERENCE FILE: ").append(referenceNames.get(i)).append("\n").append(referenceTexts.get(i).substring(0,Math.min(4500,referenceTexts.get(i).length()))).append("\n");
                    String prompt="Draft a formal Indian government/police office letter in official English. Use ONLY facts from SHORT DATA. Use references only for format, wording and style, not unrelated facts. Never invent names, dates, amounts, orders, rules or approvals. If information is missing, use [PLEASE PROVIDE ...]. Return only complete letter text.\nSHORT DATA:\n"+shortText+"\nREFERENCE LETTERS:\n"+refsText+"\nDRAFT STRUCTURE:\n"+base;
                    String answer=callOllama(prompt);
                    if(answer.trim().isEmpty())throw new Exception("Empty AI response");
                    runOnUiThread(()->{output.setText(answer);setStatus("Generated with Local AI and matching reference letters. Please verify facts.");});
                }catch(Exception e){runOnUiThread(()->{output.setText(base);setStatus("Local AI unavailable; Offline template used. "+e.getMessage());});}
            }).start();
        }else{output.setText(draft);setStatus("Offline template generated. Please verify and edit.");}
    }
    String callOllama(String prompt)throws Exception{
        String base=ollamaUrl.getText().toString().trim(); if(!base.startsWith("http"))throw new Exception("Enter Ollama URL");
        URL url=new URL(base.replaceAll("/+$","")+"/api/generate");
        JSONObject obj=new JSONObject(); obj.put("model",model.getText().toString().trim().isEmpty()?"llama3.2":model.getText().toString().trim()); obj.put("prompt",prompt); obj.put("stream",false);
        HttpURLConnection c=(HttpURLConnection)url.openConnection(); c.setRequestMethod("POST"); c.setConnectTimeout(5000); c.setReadTimeout(180000); c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json");
        c.getOutputStream().write(obj.toString().getBytes(StandardCharsets.UTF_8));
        int code=c.getResponseCode(); InputStream is=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        ByteArrayOutputStream b=new ByteArrayOutputStream(); byte[] buf=new byte[4096];int n;while((n=is.read(buf))>0)b.write(buf,0,n);
        String body=b.toString("UTF-8"); c.disconnect(); if(code<200||code>=300)throw new Exception("Ollama HTTP "+code+": "+body);
        return new JSONObject(body).optString("response","");
    }
    String blank(String s){return s==null||s.trim().isEmpty()?"_____/F/2026":s.trim();}
    void saveWord(){
        pendingLetter=output.getText().toString().trim(); if(pendingLetter.isEmpty()){Toast.makeText(this,"Generate a letter first",Toast.LENGTH_SHORT).show();return;}
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");i.putExtra(Intent.EXTRA_TITLE,"Coy_Letter.docx");startActivityForResult(i,SAVE_DOCX);
    }
    void writeDocx(Uri uri,String text)throws Exception{
        OutputStream out=getContentResolver().openOutputStream(uri); ZipOutputStream z=new ZipOutputStream(out);
        addZip(z,"[Content_Types].xml","<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>");
        addZip(z,"_rels/.rels","<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
        StringBuilder body=new StringBuilder();
        for(String line:text.split("\\n",-1)){
            String escaped=line.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
            body.append("<w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"24\"/></w:rPr><w:t xml:space=\"preserve\">").append(escaped).append("</w:t></w:r></w:p>");
        }
        String xml="<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>"+body+"<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1080\" w:right=\"1080\" w:bottom=\"1080\" w:left=\"1080\"/></w:sectPr></w:body></w:document>";
        addZip(z,"word/document.xml",xml);z.close();
    }
    void addZip(ZipOutputStream z,String name,String content)throws Exception{z.putNextEntry(new ZipEntry(name));z.write(content.getBytes(StandardCharsets.UTF_8));z.closeEntry();}
    void savePdf(){
        pendingLetter=output.getText().toString().trim();
        if(pendingLetter.isEmpty()){Toast.makeText(this,"Generate a letter first",Toast.LENGTH_SHORT).show();return;}
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/pdf"); i.putExtra(Intent.EXTRA_TITLE,"Coy_Letter.pdf"); startActivityForResult(i,SAVE_PDF);
    }
    void writePdf(Uri uri,String text)throws Exception{
        PdfDocument pdf=new PdfDocument();
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); paint.setColor(Color.BLACK); paint.setTextSize(11f);
        int pageW=595,pageH=842,left= fifty(), right=pageW-50, top=55, bottom=pageH-50;
        int pageNo=1; PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(pageW,pageH,pageNo).create());
        Canvas canvas=page.getCanvas(); float y=top; float lineHeight=16f;
        for(String para:text.split("\\n",-1)){
            String remaining=para;
            if(remaining.isEmpty()){ y+=lineHeight; }
            while(!remaining.isEmpty()){
                int max=paint.breakText(remaining,true,right-left,null);
                if(max<=0) max=Math.min(1,remaining.length());
                String line=remaining.substring(0,max);
                if(y>bottom){pdf.finishPage(page);pageNo++;page=pdf.startPage(new PdfDocument.PageInfo.Builder(pageW,pageH,pageNo).create());canvas=page.getCanvas();y=top;}
                canvas.drawText(line,left,y,paint); y+=lineHeight; remaining=remaining.substring(max);
            }
        }
        pdf.finishPage(page);
        try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Cannot create PDF");pdf.writeTo(out);}
        finally{pdf.close();}
    }
    int fifty(){return 50;}
    void shareText(){
        String s=output.getText().toString().trim();if(s.isEmpty())return;
        Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,s);startActivity(Intent.createChooser(i,"Share / Copy letter"));
    }
    void setStatus(String s){if(status!=null)status.setText(s);}
}