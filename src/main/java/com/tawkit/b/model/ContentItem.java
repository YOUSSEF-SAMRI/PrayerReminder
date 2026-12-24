package com.tawkit.b.model;

import java.util.Objects;
import java.util.UUID;

/** Un contenu religieux : verset, invocation, hadith, dhikr ou annonce. */
public class ContentItem {

    private String id;
    private ContentType type;
    private String text;             // texte arabe
    private String source;           // facultatif : peut valoir null
    private ContentContext context;
    private Integer repetitions;     // facultatif : null si sans objet
    private boolean active;

    /** Constructeur vide : nécessaire pour lire le JSON. */
    public ContentItem() {
    }

    public ContentItem(ContentType type, String text, String source,
                       ContentContext context, Integer repetitions) {
        this.id = UUID.randomUUID().toString();
        this.type = Objects.requireNonNull(type, "type obligatoire");
        this.text = Objects.requireNonNull(text, "text obligatoire");
        this.source = source;
        this.context = (context == null) ? ContentContext.ANY : context;
        this.repetitions = repetitions;
        this.active = true;
    }

    /** Copie indépendante : même identifiant, mêmes valeurs. Sert de brouillon à l'éditeur admin. */
    public ContentItem copy() {
        ContentItem copy = new ContentItem();
        copy.id = id;
        copy.type = type;
        copy.text = text;
        copy.source = source;
        copy.context = context;
        copy.repetitions = repetitions;
        copy.active = active;
        return copy;
    }

    public String getId()               { return id; }
    public ContentType getType()        { return type; }
    public String getText()             { return text; }
    public String getSource()           { return source; }
    public ContentContext getContext()  { return context; }
    public Integer getRepetitions()     { return repetitions; }
    public boolean isActive()           { return active; }

    public void setType(ContentType type)        { this.type = Objects.requireNonNull(type, "type obligatoire"); }
    public void setText(String text)             { this.text = text; }
    public void setSource(String source)         { this.source = source; }
    public void setContext(ContentContext ctx)   { this.context = ctx; }
    public void setRepetitions(Integer r)        { this.repetitions = r; }
    public void setActive(boolean active)        { this.active = active; }
}