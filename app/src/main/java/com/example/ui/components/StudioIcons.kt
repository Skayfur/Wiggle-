package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoNotTouch
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.BookOpen
import com.adamglin.phosphoricons.fill.ChartPie
import com.adamglin.phosphoricons.fill.FolderOpen
import com.adamglin.phosphoricons.fill.Gear
import com.adamglin.phosphoricons.fill.Images
import com.adamglin.phosphoricons.fill.Kanban
import com.adamglin.phosphoricons.fill.Palette
import com.adamglin.phosphoricons.fill.Smiley
import com.adamglin.phosphoricons.fill.SquaresFour
import com.adamglin.phosphoricons.fill.TextAa
import com.adamglin.phosphoricons.regular.AlignTop
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.ArrowArcLeft
import com.adamglin.phosphoricons.regular.ArrowClockwise
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowDown
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.ArrowRight
import com.adamglin.phosphoricons.regular.ArrowsClockwise
import com.adamglin.phosphoricons.regular.ArrowsHorizontal
import com.adamglin.phosphoricons.regular.ArrowsIn
import com.adamglin.phosphoricons.regular.ArrowsInSimple
import com.adamglin.phosphoricons.regular.ArrowsOut
import com.adamglin.phosphoricons.regular.ArrowsOutCardinal
import com.adamglin.phosphoricons.regular.ArrowsOutSimple
import com.adamglin.phosphoricons.regular.ArrowsVertical
import com.adamglin.phosphoricons.regular.ArrowUp
import com.adamglin.phosphoricons.regular.Book
import com.adamglin.phosphoricons.regular.BookOpen
import com.adamglin.phosphoricons.regular.BookmarkSimple
import com.adamglin.phosphoricons.regular.Bookmarks
import com.adamglin.phosphoricons.regular.BookmarksSimple
import com.adamglin.phosphoricons.regular.CalendarDots
import com.adamglin.phosphoricons.regular.CalendarX
import com.adamglin.phosphoricons.regular.Cards
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.CaretUp
import com.adamglin.phosphoricons.regular.ChartPie
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.CheckCircle
import com.adamglin.phosphoricons.regular.CircleHalf
import com.adamglin.phosphoricons.regular.ClipboardText
import com.adamglin.phosphoricons.regular.Clock
import com.adamglin.phosphoricons.regular.ClockCounterClockwise
import com.adamglin.phosphoricons.regular.CloudArrowDown
import com.adamglin.phosphoricons.regular.Code
import com.adamglin.phosphoricons.regular.Copy
import com.adamglin.phosphoricons.regular.Crop
import com.adamglin.phosphoricons.regular.Cube
import com.adamglin.phosphoricons.regular.CurrencyDollar
import com.adamglin.phosphoricons.regular.DiceFive
import com.adamglin.phosphoricons.regular.DotsThree
import com.adamglin.phosphoricons.regular.DotsThreeVertical
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.Drop
import com.adamglin.phosphoricons.regular.DropHalf
import com.adamglin.phosphoricons.regular.Eye
import com.adamglin.phosphoricons.regular.EyeSlash
import com.adamglin.phosphoricons.regular.Eyedropper
import com.adamglin.phosphoricons.regular.FilePlus
import com.adamglin.phosphoricons.regular.FileText
import com.adamglin.phosphoricons.regular.FlipHorizontal
import com.adamglin.phosphoricons.regular.FloppyDisk
import com.adamglin.phosphoricons.regular.FlowArrow
import com.adamglin.phosphoricons.regular.Folder
import com.adamglin.phosphoricons.regular.FolderDashed
import com.adamglin.phosphoricons.regular.FolderOpen
import com.adamglin.phosphoricons.regular.FolderPlus
import com.adamglin.phosphoricons.regular.Folders
import com.adamglin.phosphoricons.regular.FolderStar
import com.adamglin.phosphoricons.regular.FrameCorners
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.Globe
import com.adamglin.phosphoricons.regular.GpsFix
import com.adamglin.phosphoricons.regular.Gradient
import com.adamglin.phosphoricons.regular.GridFour
import com.adamglin.phosphoricons.regular.HandPalm
import com.adamglin.phosphoricons.regular.Hourglass
import com.adamglin.phosphoricons.regular.Image
import com.adamglin.phosphoricons.regular.Images
import com.adamglin.phosphoricons.regular.Info
import com.adamglin.phosphoricons.regular.Kanban
import com.adamglin.phosphoricons.regular.Lightning
import com.adamglin.phosphoricons.regular.List
import com.adamglin.phosphoricons.regular.ListBullets
import com.adamglin.phosphoricons.regular.ListChecks
import com.adamglin.phosphoricons.regular.Lock
import com.adamglin.phosphoricons.regular.LockOpen
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.adamglin.phosphoricons.regular.MagnifyingGlassMinus
import com.adamglin.phosphoricons.regular.MagnifyingGlassPlus
import com.adamglin.phosphoricons.regular.Minus
import com.adamglin.phosphoricons.regular.MonitorPlay
import com.adamglin.phosphoricons.regular.Moon
import com.adamglin.phosphoricons.regular.NotePencil
import com.adamglin.phosphoricons.regular.Palette
import com.adamglin.phosphoricons.regular.PaperPlaneRight
import com.adamglin.phosphoricons.regular.Pause
import com.adamglin.phosphoricons.regular.PencilSimple
import com.adamglin.phosphoricons.regular.PencilSimpleLine
import com.adamglin.phosphoricons.regular.PictureInPicture
import com.adamglin.phosphoricons.regular.Play
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.PlusSquare
import com.adamglin.phosphoricons.regular.Prohibit
import com.adamglin.phosphoricons.regular.Rows
import com.adamglin.phosphoricons.regular.SelectionAll
import com.adamglin.phosphoricons.regular.SelectionBackground
import com.adamglin.phosphoricons.regular.SelectionSlash
import com.adamglin.phosphoricons.regular.Shuffle
import com.adamglin.phosphoricons.regular.SignOut
import com.adamglin.phosphoricons.regular.SkipBack
import com.adamglin.phosphoricons.regular.SkipForward
import com.adamglin.phosphoricons.regular.SlidersHorizontal
import com.adamglin.phosphoricons.regular.Smiley
import com.adamglin.phosphoricons.regular.Sparkle
import com.adamglin.phosphoricons.regular.SpeakerHigh
import com.adamglin.phosphoricons.regular.Speedometer
import com.adamglin.phosphoricons.regular.SquareHalf
import com.adamglin.phosphoricons.regular.SquaresFour
import com.adamglin.phosphoricons.regular.Stack
import com.adamglin.phosphoricons.regular.Star
import com.adamglin.phosphoricons.regular.Stop
import com.adamglin.phosphoricons.regular.Sun
import com.adamglin.phosphoricons.regular.Swatches
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.TextAa
import com.adamglin.phosphoricons.regular.TextAlignCenter
import com.adamglin.phosphoricons.regular.TextAlignLeft
import com.adamglin.phosphoricons.regular.TextAlignRight
import com.adamglin.phosphoricons.regular.TextB
import com.adamglin.phosphoricons.regular.Textbox
import com.adamglin.phosphoricons.regular.TextItalic
import com.adamglin.phosphoricons.regular.TextUnderline
import com.adamglin.phosphoricons.regular.Timer
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.TrashSimple
import com.adamglin.phosphoricons.regular.UploadSimple
import com.adamglin.phosphoricons.regular.User
import com.adamglin.phosphoricons.regular.Warning
import com.adamglin.phosphoricons.regular.WarningCircle
import com.adamglin.phosphoricons.regular.Wind
import com.adamglin.phosphoricons.regular.X
import com.adamglin.phosphoricons.regular.YoutubeLogo
import com.example.StudioTab
import com.example.data.StudioIconPack

val LocalStudioIconPack = staticCompositionLocalOf { StudioIconPack.MATERIAL }

private val phosphorMap: Map<ImageVector, ImageVector> by lazy {
    mapOf(
        // AutoMirrored
        Icons.AutoMirrored.Outlined.MenuBook to PhosphorIcons.Regular.BookOpen,
        Icons.AutoMirrored.Rounded.ArrowBack to PhosphorIcons.Regular.ArrowLeft,
        Icons.AutoMirrored.Rounded.ArrowForward to PhosphorIcons.Regular.ArrowRight,
        Icons.AutoMirrored.Rounded.FormatAlignLeft to PhosphorIcons.Regular.TextAlignLeft,
        Icons.AutoMirrored.Rounded.FormatAlignRight to PhosphorIcons.Regular.TextAlignRight,
        Icons.AutoMirrored.Rounded.KeyboardArrowLeft to PhosphorIcons.Regular.CaretLeft,
        Icons.AutoMirrored.Rounded.KeyboardArrowRight to PhosphorIcons.Regular.CaretRight,
        Icons.AutoMirrored.Rounded.Logout to PhosphorIcons.Regular.SignOut,
        Icons.AutoMirrored.Rounded.MenuBook to PhosphorIcons.Regular.BookOpen,
        Icons.AutoMirrored.Rounded.OpenInNew to PhosphorIcons.Regular.ArrowsOutSimple,
        Icons.AutoMirrored.Rounded.Redo to PhosphorIcons.Regular.ArrowClockwise,
        Icons.AutoMirrored.Rounded.Send to PhosphorIcons.Regular.PaperPlaneRight,
        Icons.AutoMirrored.Rounded.Undo to PhosphorIcons.Regular.ArrowCounterClockwise,
        Icons.AutoMirrored.Rounded.ViewList to PhosphorIcons.Regular.ListBullets,
        // Default
        Icons.Default.GridOn to PhosphorIcons.Regular.GridFour,
        Icons.Default.Refresh to PhosphorIcons.Regular.ArrowsClockwise,
        Icons.Default.ViewInAr to PhosphorIcons.Regular.Cube,
        Icons.Default.ZoomIn to PhosphorIcons.Regular.MagnifyingGlassPlus,
        Icons.Default.ZoomOut to PhosphorIcons.Regular.MagnifyingGlassMinus,
        // Outlined
        Icons.Outlined.Assignment to PhosphorIcons.Regular.Kanban,
        Icons.Outlined.DarkMode to PhosphorIcons.Regular.Moon,
        Icons.Outlined.Dashboard to PhosphorIcons.Regular.SquaresFour,
        Icons.Outlined.Face to PhosphorIcons.Regular.Smiley,
        Icons.Outlined.Flare to PhosphorIcons.Regular.Sparkle,
        Icons.Outlined.FolderOpen to PhosphorIcons.Regular.FolderOpen,
        Icons.Outlined.LightMode to PhosphorIcons.Regular.Sun,
        Icons.Outlined.Palette to PhosphorIcons.Regular.Palette,
        Icons.Outlined.PhotoLibrary to PhosphorIcons.Regular.Images,
        Icons.Outlined.PieChart to PhosphorIcons.Regular.ChartPie,
        Icons.Outlined.Settings to PhosphorIcons.Regular.Gear,
        Icons.Outlined.TextFields to PhosphorIcons.Regular.TextAa,
        Icons.Outlined.WaterDrop to PhosphorIcons.Regular.Drop,
        // Rounded
        Icons.Rounded.AccountTree to PhosphorIcons.Regular.FlowArrow,
        Icons.Rounded.Add to PhosphorIcons.Regular.Plus,
        Icons.Rounded.AddBox to PhosphorIcons.Regular.PlusSquare,
        Icons.Rounded.AddPhotoAlternate to PhosphorIcons.Regular.Image,
        Icons.Rounded.Air to PhosphorIcons.Regular.Wind,
        Icons.Rounded.Archive to PhosphorIcons.Regular.Archive,
        Icons.Rounded.ArrowDownward to PhosphorIcons.Regular.ArrowDown,
        Icons.Rounded.ArrowUpward to PhosphorIcons.Regular.ArrowUp,
        Icons.Rounded.AspectRatio to PhosphorIcons.Regular.FrameCorners,
        Icons.Rounded.Assignment to PhosphorIcons.Regular.Kanban,
        Icons.Rounded.AutoAwesome to PhosphorIcons.Regular.Sparkle,
        Icons.Rounded.AutoStories to PhosphorIcons.Regular.BookOpen,
        Icons.Rounded.Block to PhosphorIcons.Regular.Prohibit,
        Icons.Rounded.BlurOn to PhosphorIcons.Regular.Gradient,
        Icons.Rounded.Bolt to PhosphorIcons.Regular.Lightning,
        Icons.Rounded.Book to PhosphorIcons.Regular.Book,
        Icons.Rounded.BookmarkAdd to PhosphorIcons.Regular.BookmarkSimple,
        Icons.Rounded.Bookmarks to PhosphorIcons.Regular.Bookmarks,
        Icons.Rounded.CalendarMonth to PhosphorIcons.Regular.CalendarDots,
        Icons.Rounded.Casino to PhosphorIcons.Regular.DiceFive,
        Icons.Rounded.CenterFocusStrong to PhosphorIcons.Regular.GpsFix,
        Icons.Rounded.Check to PhosphorIcons.Regular.Check,
        Icons.Rounded.CheckCircle to PhosphorIcons.Regular.CheckCircle,
        Icons.Rounded.Checklist to PhosphorIcons.Regular.ListChecks,
        Icons.Rounded.ChevronLeft to PhosphorIcons.Regular.CaretLeft,
        Icons.Rounded.ChevronRight to PhosphorIcons.Regular.CaretRight,
        Icons.Rounded.Clear to PhosphorIcons.Regular.X,
        Icons.Rounded.Close to PhosphorIcons.Regular.X,
        Icons.Rounded.CloudDownload to PhosphorIcons.Regular.CloudArrowDown,
        Icons.Rounded.Code to PhosphorIcons.Regular.Code,
        Icons.Rounded.Collections to PhosphorIcons.Regular.Images,
        Icons.Rounded.CollectionsBookmark to PhosphorIcons.Regular.BookmarksSimple,
        Icons.Rounded.Colorize to PhosphorIcons.Regular.Eyedropper,
        Icons.Rounded.ColorLens to PhosphorIcons.Regular.Swatches,
        Icons.Rounded.Compare to PhosphorIcons.Regular.SquareHalf,
        Icons.Rounded.Compress to PhosphorIcons.Regular.ArrowsIn,
        Icons.Rounded.ContentCopy to PhosphorIcons.Regular.Copy,
        Icons.Rounded.ContentPaste to PhosphorIcons.Regular.ClipboardText,
        Icons.Rounded.Contrast to PhosphorIcons.Regular.CircleHalf,
        Icons.Rounded.CreateNewFolder to PhosphorIcons.Regular.FolderPlus,
        Icons.Rounded.Crop to PhosphorIcons.Regular.Crop,
        Icons.Rounded.CropFree to PhosphorIcons.Regular.FrameCorners,
        Icons.Rounded.DarkMode to PhosphorIcons.Regular.Moon,
        Icons.Rounded.Dashboard to PhosphorIcons.Regular.SquaresFour,
        Icons.Rounded.Delete to PhosphorIcons.Regular.Trash,
        Icons.Rounded.DeleteOutline to PhosphorIcons.Regular.TrashSimple,
        Icons.Rounded.Description to PhosphorIcons.Regular.FileText,
        Icons.Rounded.DoNotTouch to PhosphorIcons.Regular.HandPalm,
        Icons.Rounded.Download to PhosphorIcons.Regular.DownloadSimple,
        Icons.Rounded.DriveFileMove to PhosphorIcons.Regular.FolderDashed,
        Icons.Rounded.DriveFileRenameOutline to PhosphorIcons.Regular.PencilSimpleLine,
        Icons.Rounded.Edit to PhosphorIcons.Regular.PencilSimple,
        Icons.Rounded.EditNote to PhosphorIcons.Regular.NotePencil,
        Icons.Rounded.ErrorOutline to PhosphorIcons.Regular.WarningCircle,
        Icons.Rounded.EventBusy to PhosphorIcons.Regular.CalendarX,
        Icons.Rounded.ExpandLess to PhosphorIcons.Regular.CaretUp,
        Icons.Rounded.ExpandMore to PhosphorIcons.Regular.CaretDown,
        Icons.Rounded.Face to PhosphorIcons.Regular.Smiley,
        Icons.Rounded.FileUpload to PhosphorIcons.Regular.UploadSimple,
        Icons.Rounded.FitScreen to PhosphorIcons.Regular.ArrowsInSimple,
        Icons.Rounded.Flip to PhosphorIcons.Regular.FlipHorizontal,
        Icons.Rounded.Folder to PhosphorIcons.Regular.Folder,
        Icons.Rounded.FolderCopy to PhosphorIcons.Regular.Folders,
        Icons.Rounded.FolderOpen to PhosphorIcons.Regular.FolderOpen,
        Icons.Rounded.FolderSpecial to PhosphorIcons.Regular.FolderStar,
        Icons.Rounded.FontDownload to PhosphorIcons.Regular.Textbox,
        Icons.Rounded.FormatAlignCenter to PhosphorIcons.Regular.TextAlignCenter,
        Icons.Rounded.FormatBold to PhosphorIcons.Regular.TextB,
        Icons.Rounded.FormatItalic to PhosphorIcons.Regular.TextItalic,
        Icons.Rounded.FormatUnderlined to PhosphorIcons.Regular.TextUnderline,
        Icons.Rounded.Fullscreen to PhosphorIcons.Regular.ArrowsOut,
        Icons.Rounded.FullscreenExit to PhosphorIcons.Regular.ArrowsIn,
        Icons.Rounded.Gradient to PhosphorIcons.Regular.Gradient,
        Icons.Rounded.GridOn to PhosphorIcons.Regular.GridFour,
        Icons.Rounded.GridView to PhosphorIcons.Regular.GridFour,
        Icons.Rounded.Image to PhosphorIcons.Regular.Image,
        Icons.Rounded.ImageSearch to PhosphorIcons.Regular.MagnifyingGlass,
        Icons.Rounded.Info to PhosphorIcons.Regular.Info,
        Icons.Rounded.KeyboardArrowDown to PhosphorIcons.Regular.CaretDown,
        Icons.Rounded.Label to PhosphorIcons.Regular.Tag,
        Icons.Rounded.Language to PhosphorIcons.Regular.Globe,
        Icons.Rounded.Layers to PhosphorIcons.Regular.Stack,
        Icons.Rounded.LayersClear to PhosphorIcons.Regular.SelectionSlash,
        Icons.Rounded.LightMode to PhosphorIcons.Regular.Sun,
        Icons.Rounded.Lock to PhosphorIcons.Regular.Lock,
        Icons.Rounded.LockOpen to PhosphorIcons.Regular.LockOpen,
        Icons.Rounded.Menu to PhosphorIcons.Regular.List,
        Icons.Rounded.MoreHoriz to PhosphorIcons.Regular.DotsThree,
        Icons.Rounded.MoreVert to PhosphorIcons.Regular.DotsThreeVertical,
        Icons.Rounded.NoteAdd to PhosphorIcons.Regular.FilePlus,
        Icons.Rounded.Opacity to PhosphorIcons.Regular.DropHalf,
        Icons.Rounded.OpenInFull to PhosphorIcons.Regular.ArrowsOutSimple,
        Icons.Rounded.OpenWith to PhosphorIcons.Regular.ArrowsOutCardinal,
        Icons.Rounded.Palette to PhosphorIcons.Regular.Palette,
        Icons.Rounded.Pause to PhosphorIcons.Regular.Pause,
        Icons.Rounded.Payments to PhosphorIcons.Regular.CurrencyDollar,
        Icons.Rounded.Person to PhosphorIcons.Regular.User,
        Icons.Rounded.PhotoLibrary to PhosphorIcons.Regular.Images,
        Icons.Rounded.PictureInPictureAlt to PhosphorIcons.Regular.PictureInPicture,
        Icons.Rounded.PieChart to PhosphorIcons.Regular.ChartPie,
        Icons.Rounded.PlayArrow to PhosphorIcons.Regular.Play,
        Icons.Rounded.PlaylistAddCheck to PhosphorIcons.Regular.ListChecks,
        Icons.Rounded.Public to PhosphorIcons.Regular.Globe,
        Icons.Rounded.Refresh to PhosphorIcons.Regular.ArrowsClockwise,
        Icons.Rounded.Remove to PhosphorIcons.Regular.Minus,
        Icons.Rounded.RestartAlt to PhosphorIcons.Regular.ArrowCounterClockwise,
        Icons.Rounded.Restore to PhosphorIcons.Regular.ClockCounterClockwise,
        Icons.Rounded.RestoreFromTrash to PhosphorIcons.Regular.ArrowArcLeft,
        Icons.Rounded.Rotate90DegreesCw to PhosphorIcons.Regular.ArrowClockwise,
        Icons.Rounded.RotateRight to PhosphorIcons.Regular.ArrowClockwise,
        Icons.Rounded.Save to PhosphorIcons.Regular.FloppyDisk,
        Icons.Rounded.Schedule to PhosphorIcons.Regular.Clock,
        Icons.Rounded.Search to PhosphorIcons.Regular.MagnifyingGlass,
        Icons.Rounded.SelectAll to PhosphorIcons.Regular.SelectionAll,
        Icons.Rounded.Sell to PhosphorIcons.Regular.Tag,
        Icons.Rounded.SentimentSatisfied to PhosphorIcons.Regular.Smiley,
        Icons.Rounded.Settings to PhosphorIcons.Regular.Gear,
        Icons.Rounded.Shuffle to PhosphorIcons.Regular.Shuffle,
        Icons.Rounded.SkipNext to PhosphorIcons.Regular.SkipForward,
        Icons.Rounded.SkipPrevious to PhosphorIcons.Regular.SkipBack,
        Icons.Rounded.Slideshow to PhosphorIcons.Regular.MonitorPlay,
        Icons.Rounded.SmartDisplay to PhosphorIcons.Regular.YoutubeLogo,
        Icons.Rounded.Speed to PhosphorIcons.Regular.Speedometer,
        Icons.Rounded.Star to PhosphorIcons.Regular.Star,
        Icons.Rounded.Stop to PhosphorIcons.Regular.Stop,
        Icons.Rounded.Style to PhosphorIcons.Regular.Swatches,
        Icons.Rounded.SwapHoriz to PhosphorIcons.Regular.ArrowsHorizontal,
        Icons.Rounded.SwapVert to PhosphorIcons.Regular.ArrowsVertical,
        Icons.Rounded.SystemUpdate to PhosphorIcons.Regular.DownloadSimple,
        Icons.Rounded.TextFields to PhosphorIcons.Regular.TextAa,
        Icons.Rounded.Timer to PhosphorIcons.Regular.Timer,
        Icons.Rounded.TimerOff to PhosphorIcons.Regular.Hourglass,
        Icons.Rounded.Tune to PhosphorIcons.Regular.SlidersHorizontal,
        Icons.Rounded.UnfoldLess to PhosphorIcons.Regular.ArrowsIn,
        Icons.Rounded.UnfoldMore to PhosphorIcons.Regular.ArrowsOut,
        Icons.Rounded.VerticalAlignTop to PhosphorIcons.Regular.AlignTop,
        Icons.Rounded.ViewAgenda to PhosphorIcons.Regular.Rows,
        Icons.Rounded.ViewCarousel to PhosphorIcons.Regular.Cards,
        Icons.Rounded.ViewInAr to PhosphorIcons.Regular.Cube,
        Icons.Rounded.Visibility to PhosphorIcons.Regular.Eye,
        Icons.Rounded.VisibilityOff to PhosphorIcons.Regular.EyeSlash,
        Icons.Rounded.VolumeUp to PhosphorIcons.Regular.SpeakerHigh,
        Icons.Rounded.WarningAmber to PhosphorIcons.Regular.Warning,
        Icons.Rounded.Workspaces to PhosphorIcons.Regular.SelectionBackground,
        Icons.Rounded.ZoomIn to PhosphorIcons.Regular.MagnifyingGlassPlus,
        Icons.Rounded.ZoomOutMap to PhosphorIcons.Regular.ArrowsOut
    )
}

fun resolveStudioIcon(material: ImageVector, pack: StudioIconPack): ImageVector {
    if (pack != StudioIconPack.PHOSPHOR) return material
    return phosphorMap[material] ?: material
}

fun resolveStudioTabIcon(tab: StudioTab, selected: Boolean, pack: StudioIconPack): ImageVector {
    if (pack != StudioIconPack.PHOSPHOR) {
        return if (selected) tab.selectedIcon else tab.unselectedIcon
    }
    return when (tab) {
        StudioTab.REFERENCES -> if (selected) PhosphorIcons.Fill.Images else PhosphorIcons.Regular.Images
        StudioTab.BOARD -> if (selected) PhosphorIcons.Fill.SquaresFour else PhosphorIcons.Regular.SquaresFour
        StudioTab.TEXTO -> if (selected) PhosphorIcons.Fill.TextAa else PhosphorIcons.Regular.TextAa
        StudioTab.CHARACTERS -> if (selected) PhosphorIcons.Fill.Smiley else PhosphorIcons.Regular.Smiley
        StudioTab.COLOR -> if (selected) PhosphorIcons.Fill.Palette else PhosphorIcons.Regular.Palette
        StudioTab.SKETCHBOOK -> if (selected) PhosphorIcons.Fill.BookOpen else PhosphorIcons.Regular.BookOpen
        StudioTab.ORGANIZER -> if (selected) PhosphorIcons.Fill.FolderOpen else PhosphorIcons.Regular.FolderOpen
        StudioTab.COMMISSIONS -> if (selected) PhosphorIcons.Fill.Kanban else PhosphorIcons.Regular.Kanban
        StudioTab.ROULETTE -> if (selected) PhosphorIcons.Fill.ChartPie else PhosphorIcons.Regular.ChartPie
        StudioTab.SETTINGS -> if (selected) PhosphorIcons.Fill.Gear else PhosphorIcons.Regular.Gear
    }
}

@Composable
fun studioIcon(material: ImageVector): ImageVector =
    resolveStudioIcon(material, LocalStudioIconPack.current)

@Composable
fun StudioIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    androidx.compose.material3.Icon(
        imageVector = resolveStudioIcon(imageVector, LocalStudioIconPack.current),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}
