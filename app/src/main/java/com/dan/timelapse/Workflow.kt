package com.dan.timelapse

internal enum class Action(val label:String,val icon:Int){
    PHOTOS("JPEG +",R.drawable.studio_photo), FOLDER("Folder",R.drawable.studio_folder),
    FRAMES("Frames",R.drawable.studio_frames), SETTINGS("Settings",R.drawable.studio_settings),
    SCAN("Scan",R.drawable.studio_star), RESCAN("Rescan",R.drawable.studio_star),
    FINDER("Meteor Finder",R.drawable.studio_star), ANALYZE("Analyze",R.drawable.studio_star),
    REVIEW("Photo list",R.drawable.studio_frames), TRACE("Trace",R.drawable.studio_right),
    MERGE("Choose merge",R.drawable.studio_right), BASE("Show base",R.drawable.studio_photo),
    PREVIEW("Preview",R.drawable.studio_play), PHOTO("Export photo",R.drawable.studio_save),
    VIDEO("Export MP4",R.drawable.studio_save)
}

internal data class Actions(val secondary:Action,val primary:Action)

// Order matters. Never lead an empty or unreviewed sequence straight to an encoder.
internal fun actionsFor(mode:OutputMode,total:Int,selected:Int,analyzed:Boolean,
                        baseExcluded:Boolean,kept:Int,visible:Int,adjusting:Boolean):Actions {
    if(total==0)return Actions(Action.PHOTOS,Action.FOLDER)
    if(mode.sky && analyzed && baseExcluded)return Actions(Action.FRAMES,Action.BASE)
    if(selected==0 || mode.sky && selected<2 && !analyzed)return Actions(Action.FOLDER,Action.FRAMES)
    if(mode==OutputMode.FINDER){
        if(!analyzed || adjusting)return Actions(Action.SETTINGS,Action.SCAN)
        return Actions(Action.RESCAN,when {
            kept>0 -> Action.MERGE
            visible>0 -> Action.REVIEW
            else -> Action.TRACE
        })
    }
    if(mode.sky && !analyzed)return Actions(Action.FINDER,Action.ANALYZE)
    if(mode.sky && kept==0)return Actions(Action.SETTINGS,Action.FINDER)
    return Actions(Action.PREVIEW,if(mode.video)Action.VIDEO else Action.PHOTO)
}
