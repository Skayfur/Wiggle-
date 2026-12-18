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
import com.adamglin.phosphoricons.fill.AlignTop
import com.adamglin.phosphoricons.fill.Archive
import com.adamglin.phosphoricons.fill.ArrowArcLeft
import com.adamglin.phosphoricons.fill.ArrowClockwise
import com.adamglin.phosphoricons.fill.ArrowCounterClockwise
import com.adamglin.phosphoricons.fill.ArrowDown
import com.adamglin.phosphoricons.fill.ArrowLeft
import com.adamglin.phosphoricons.fill.ArrowRight
import com.adamglin.phosphoricons.fill.ArrowsClockwise
import com.adamglin.phosphoricons.fill.ArrowsHorizontal
import com.adamglin.phosphoricons.fill.ArrowsIn
import com.adamglin.phosphoricons.fill.ArrowsInSimple
import com.adamglin.phosphoricons.fill.ArrowsOut
import com.adamglin.phosphoricons.fill.ArrowsOutCardinal
import com.adamglin.phosphoricons.fill.ArrowsOutSimple
import com.adamglin.phosphoricons.fill.ArrowsVertical
import com.adamglin.phosphoricons.fill.ArrowUp
import com.adamglin.phosphoricons.fill.Book
import com.adamglin.phosphoricons.fill.BookOpen
import com.adamglin.phosphoricons.fill.BookmarkSimple
import com.adamglin.phosphoricons.fill.Bookmarks
import com.adamglin.phosphoricons.fill.BookmarksSimple
import com.adamglin.phosphoricons.fill.CalendarDots
import com.adamglin.phosphoricons.fill.CalendarX
import com.adamglin.phosphoricons.fill.Cards
import com.adamglin.phosphoricons.fill.CaretDown
import com.adamglin.phosphoricons.fill.CaretLeft
import com.adamglin.phosphoricons.fill.CaretRight
import com.adamglin.phosphoricons.fill.CaretUp
import com.adamglin.phosphoricons.fill.ChartPie
import com.adamglin.phosphoricons.fill.Check
import com.adamglin.phosphoricons.fill.CheckCircle
import com.adamglin.phosphoricons.fill.CircleHalf
import com.adamglin.phosphoricons.fill.ClipboardText
import com.adamglin.phosphoricons.fill.Clock
import com.adamglin.phosphoricons.fill.ClockCounterClockwise
import com.adamglin.phosphoricons.fill.CloudArrowDown
import com.adamglin.phosphoricons.fill.Code
import com.adamglin.phosphoricons.fill.Copy
import com.adamglin.phosphoricons.fill.Crop
import com.adamglin.phosphoricons.fill.Cube
import com.adamglin.phosphoricons.fill.CurrencyDollar
import com.adamglin.phosphoricons.fill.DiceFive
import com.adamglin.phosphoricons.fill.DotsThree
import com.adamglin.phosphoricons.fill.DotsThreeVertical
import com.adamglin.phosphoricons.fill.DownloadSimple
import com.adamglin.phosphoricons.fill.Drop
import com.adamglin.phosphoricons.fill.DropHalf
import com.adamglin.phosphoricons.fill.Eye
import com.adamglin.phosphoricons.fill.EyeSlash
import com.adamglin.phosphoricons.fill.Eyedropper
import com.adamglin.phosphoricons.fill.FilePlus
import com.adamglin.phosphoricons.fill.FileText
import com.adamglin.phosphoricons.fill.FlipHorizontal
import com.adamglin.phosphoricons.fill.FloppyDisk
import com.adamglin.phosphoricons.fill.FlowArrow
import com.adamglin.phosphoricons.fill.Folder
import com.adamglin.phosphoricons.fill.FolderDashed
import com.adamglin.phosphoricons.fill.FolderOpen
import com.adamglin.phosphoricons.fill.FolderPlus
import com.adamglin.phosphoricons.fill.Folders
import com.adamglin.phosphoricons.fill.FolderStar
import com.adamglin.phosphoricons.fill.FrameCorners
import com.adamglin.phosphoricons.fill.Gear
import com.adamglin.phosphoricons.fill.Globe
import com.adamglin.phosphoricons.fill.GpsFix
import com.adamglin.phosphoricons.fill.Gradient
import com.adamglin.phosphoricons.fill.GridFour
import com.adamglin.phosphoricons.fill.HandPalm
import com.adamglin.phosphoricons.fill.Hourglass
import com.adamglin.phosphoricons.fill.Image
import com.adamglin.phosphoricons.fill.Images
import com.adamglin.phosphoricons.fill.Info
import com.adamglin.phosphoricons.fill.Kanban
import com.adamglin.phosphoricons.fill.Lightning
import com.adamglin.phosphoricons.fill.List
import com.adamglin.phosphoricons.fill.ListBullets
import com.adamglin.phosphoricons.fill.ListChecks
import com.adamglin.phosphoricons.fill.Lock
import com.adamglin.phosphoricons.fill.LockOpen
import com.adamglin.phosphoricons.fill.MagnifyingGlass
import com.adamglin.phosphoricons.fill.MagnifyingGlassMinus
import com.adamglin.phosphoricons.fill.MagnifyingGlassPlus
import com.adamglin.phosphoricons.fill.Minus
import com.adamglin.phosphoricons.fill.MonitorPlay
import com.adamglin.phosphoricons.fill.Moon
import com.adamglin.phosphoricons.fill.NotePencil
import com.adamglin.phosphoricons.fill.Palette
import com.adamglin.phosphoricons.fill.PaperPlaneRight
import com.adamglin.phosphoricons.fill.Pause
import com.adamglin.phosphoricons.fill.PencilSimple
import com.adamglin.phosphoricons.fill.PencilSimpleLine
import com.adamglin.phosphoricons.fill.PictureInPicture
import com.adamglin.phosphoricons.fill.Play
import com.adamglin.phosphoricons.fill.Plus
import com.adamglin.phosphoricons.fill.PlusSquare
import com.adamglin.phosphoricons.fill.Prohibit
import com.adamglin.phosphoricons.fill.Rows
import com.adamglin.phosphoricons.fill.SelectionAll
import com.adamglin.phosphoricons.fill.SelectionBackground
import com.adamglin.phosphoricons.fill.SelectionSlash
import com.adamglin.phosphoricons.fill.Shuffle
import com.adamglin.phosphoricons.fill.SignOut
import com.adamglin.phosphoricons.fill.SkipBack
import com.adamglin.phosphoricons.fill.SkipForward
import com.adamglin.phosphoricons.fill.SlidersHorizontal
import com.adamglin.phosphoricons.fill.Smiley
import com.adamglin.phosphoricons.fill.Sparkle
import com.adamglin.phosphoricons.fill.SpeakerHigh
import com.adamglin.phosphoricons.fill.Speedometer
import com.adamglin.phosphoricons.fill.SquareHalf
import com.adamglin.phosphoricons.fill.SquaresFour
import com.adamglin.phosphoricons.fill.Stack
import com.adamglin.phosphoricons.fill.Star
import com.adamglin.phosphoricons.fill.Stop
import com.adamglin.phosphoricons.fill.Sun
import com.adamglin.phosphoricons.fill.Swatches
import com.adamglin.phosphoricons.fill.Tag
import com.adamglin.phosphoricons.fill.TextAa
import com.adamglin.phosphoricons.fill.TextAlignCenter
import com.adamglin.phosphoricons.fill.TextAlignLeft
import com.adamglin.phosphoricons.fill.TextAlignRight
import com.adamglin.phosphoricons.fill.TextB
import com.adamglin.phosphoricons.fill.Textbox
import com.adamglin.phosphoricons.fill.TextItalic
import com.adamglin.phosphoricons.fill.TextUnderline
import com.adamglin.phosphoricons.fill.Timer
import com.adamglin.phosphoricons.fill.Trash
import com.adamglin.phosphoricons.fill.TrashSimple
import com.adamglin.phosphoricons.fill.UploadSimple
import com.adamglin.phosphoricons.fill.User
import com.adamglin.phosphoricons.fill.Warning
import com.adamglin.phosphoricons.fill.WarningCircle
import com.adamglin.phosphoricons.fill.Wind
import com.adamglin.phosphoricons.fill.X
import com.adamglin.phosphoricons.fill.YoutubeLogo
import com.adamglin.phosphoricons.regular.BookOpen as RegularBookOpen
import com.adamglin.phosphoricons.regular.ChartPie as RegularChartPie
import com.adamglin.phosphoricons.regular.FolderOpen as RegularFolderOpen
import com.adamglin.phosphoricons.regular.Gear as RegularGear
import com.adamglin.phosphoricons.regular.Images as RegularImages
import com.adamglin.phosphoricons.regular.Kanban as RegularKanban
import com.adamglin.phosphoricons.regular.Palette as RegularPalette
import com.adamglin.phosphoricons.regular.Smiley as RegularSmiley
import com.adamglin.phosphoricons.regular.SquaresFour as RegularSquaresFour
import com.adamglin.phosphoricons.regular.TextAa as RegularTextAa
import com.example.StudioTab
import com.example.data.StudioIconPack

val LocalStudioIconPack = staticCompositionLocalOf { StudioIconPack.MATERIAL }

private val phosphorMap: Map<ImageVector, ImageVector> by lazy {
    mapOf(
        // AutoMirrored
        Icons.AutoMirrored.Outlined.MenuBook to PhosphorIcons.Fill.BookOpen,
        Icons.AutoMirrored.Rounded.ArrowBack to PhosphorIcons.Fill.ArrowLeft,
        Icons.AutoMirrored.Rounded.ArrowForward to PhosphorIcons.Fill.ArrowRight,
        Icons.AutoMirrored.Rounded.FormatAlignLeft to PhosphorIcons.Fill.TextAlignLeft,
        Icons.AutoMirrored.Rounded.FormatAlignRight to PhosphorIcons.Fill.TextAlignRight,
        Icons.AutoMirrored.Rounded.KeyboardArrowLeft to PhosphorIcons.Fill.CaretLeft,
        Icons.AutoMirrored.Rounded.KeyboardArrowRight to PhosphorIcons.Fill.CaretRight,
        Icons.AutoMirrored.Rounded.Logout to PhosphorIcons.Fill.SignOut,
        Icons.AutoMirrored.Rounded.MenuBook to PhosphorIcons.Fill.BookOpen,
        Icons.AutoMirrored.Rounded.OpenInNew to PhosphorIcons.Fill.ArrowsOutSimple,
        Icons.AutoMirrored.Rounded.Redo to PhosphorIcons.Fill.ArrowClockwise,
        Icons.AutoMirrored.Rounded.Send to PhosphorIcons.Fill.PaperPlaneRight,
        Icons.AutoMirrored.Rounded.Undo to PhosphorIcons.Fill.ArrowCounterClockwise,
        Icons.AutoMirrored.Rounded.ViewList to PhosphorIcons.Fill.ListBullets,
        // Default
        Icons.Default.GridOn to PhosphorIcons.Fill.GridFour,
        Icons.Default.Refresh to PhosphorIcons.Fill.ArrowsClockwise,
        Icons.Default.ViewInAr to PhosphorIcons.Fill.Cube,
        Icons.Default.ZoomIn to PhosphorIcons.Fill.MagnifyingGlassPlus,
        Icons.Default.ZoomOut to PhosphorIcons.Fill.MagnifyingGlassMinus,
        // Outlined
        Icons.Outlined.Assignment to PhosphorIcons.Fill.Kanban,
        Icons.Outlined.DarkMode to PhosphorIcons.Fill.Moon,
        Icons.Outlined.Dashboard to PhosphorIcons.Fill.SquaresFour,
        Icons.Outlined.Face to PhosphorIcons.Fill.Smiley,
        Icons.Outlined.Flare to PhosphorIcons.Fill.Sparkle,
        Icons.Outlined.FolderOpen to PhosphorIcons.Fill.FolderOpen,
        Icons.Outlined.LightMode to PhosphorIcons.Fill.Sun,
        Icons.Outlined.Palette to PhosphorIcons.Fill.Palette,
        Icons.Outlined.PhotoLibrary to PhosphorIcons.Fill.Images,
        Icons.Outlined.PieChart to PhosphorIcons.Fill.ChartPie,
        Icons.Outlined.Settings to PhosphorIcons.Fill.Gear,
        Icons.Outlined.TextFields to PhosphorIcons.Fill.TextAa,
        Icons.Outlined.WaterDrop to PhosphorIcons.Fill.Drop,
        // Rounded
        Icons.Rounded.AccountTree to PhosphorIcons.Fill.FlowArrow,
        Icons.Rounded.Add to PhosphorIcons.Fill.Plus,
        Icons.Rounded.AddBox to PhosphorIcons.Fill.PlusSquare,
        Icons.Rounded.AddPhotoAlternate to PhosphorIcons.Fill.Image,
        Icons.Rounded.Air to PhosphorIcons.Fill.Wind,
        Icons.Rounded.Archive to PhosphorIcons.Fill.Archive,
        Icons.Rounded.ArrowDownward to PhosphorIcons.Fill.ArrowDown,
        Icons.Rounded.ArrowUpward to PhosphorIcons.Fill.ArrowUp,
        Icons.Rounded.AspectRatio to PhosphorIcons.Fill.FrameCorners,
        Icons.Rounded.Assignment to PhosphorIcons.Fill.Kanban,
        Icons.Rounded.AutoAwesome to PhosphorIcons.Fill.Sparkle,
        Icons.Rounded.AutoStories to PhosphorIcons.Fill.BookOpen,
        Icons.Rounded.Block to PhosphorIcons.Fill.Prohibit,
        Icons.Rounded.BlurOn to PhosphorIcons.Fill.Gradient,
        Icons.Rounded.Bolt to PhosphorIcons.Fill.Lightning,
        Icons.Rounded.Book to PhosphorIcons.Fill.Book,
        Icons.Rounded.BookmarkAdd to PhosphorIcons.Fill.BookmarkSimple,
        Icons.Rounded.Bookmarks to PhosphorIcons.Fill.Bookmarks,
        Icons.Rounded.CalendarMonth to PhosphorIcons.Fill.CalendarDots,
        Icons.Rounded.Casino to PhosphorIcons.Fill.DiceFive,
        Icons.Rounded.CenterFocusStrong to PhosphorIcons.Fill.GpsFix,
        Icons.Rounded.Check to PhosphorIcons.Fill.Check,
        Icons.Rounded.CheckCircle to PhosphorIcons.Fill.CheckCircle,
        Icons.Rounded.Checklist to PhosphorIcons.Fill.ListChecks,
        Icons.Rounded.ChevronLeft to PhosphorIcons.Fill.CaretLeft,
        Icons.Rounded.ChevronRight to PhosphorIcons.Fill.CaretRight,
        Icons.Rounded.Clear to PhosphorIcons.Fill.X,
        Icons.Rounded.Close to PhosphorIcons.Fill.X,
        Icons.Rounded.CloudDownload to PhosphorIcons.Fill.CloudArrowDown,
        Icons.Rounded.Code to PhosphorIcons.Fill.Code,
        Icons.Rounded.Collections to PhosphorIcons.Fill.Images,
        Icons.Rounded.CollectionsBookmark to PhosphorIcons.Fill.BookmarksSimple,
        Icons.Rounded.Colorize to PhosphorIcons.Fill.Eyedropper,
        Icons.Rounded.ColorLens to PhosphorIcons.Fill.Swatches,
        Icons.Rounded.Compare to PhosphorIcons.Fill.SquareHalf,
        Icons.Rounded.Compress to PhosphorIcons.Fill.ArrowsIn,
        Icons.Rounded.ContentCopy to PhosphorIcons.Fill.Copy,
        Icons.Rounded.ContentPaste to PhosphorIcons.Fill.ClipboardText,
        Icons.Rounded.Contrast to PhosphorIcons.Fill.CircleHalf,
        Icons.Rounded.CreateNewFolder to PhosphorIcons.Fill.FolderPlus,
        Icons.Rounded.Crop to PhosphorIcons.Fill.Crop,
        Icons.Rounded.CropFree to PhosphorIcons.Fill.FrameCorners,
        Icons.Rounded.DarkMode to PhosphorIcons.Fill.Moon,
        Icons.Rounded.Dashboard to PhosphorIcons.Fill.SquaresFour,
        Icons.Rounded.Delete to PhosphorIcons.Fill.Trash,
        Icons.Rounded.DeleteOutline to PhosphorIcons.Fill.TrashSimple,
        Icons.Rounded.Description to PhosphorIcons.Fill.FileText,
        Icons.Rounded.DoNotTouch to PhosphorIcons.Fill.HandPalm,
        Icons.Rounded.Download to PhosphorIcons.Fill.DownloadSimple,
        Icons.Rounded.DriveFileMove to PhosphorIcons.Fill.FolderDashed,
        Icons.Rounded.DriveFileRenameOutline to PhosphorIcons.Fill.PencilSimpleLine,
        Icons.Rounded.Edit to PhosphorIcons.Fill.PencilSimple,
        Icons.Rounded.EditNote to PhosphorIcons.Fill.NotePencil,
        Icons.Rounded.ErrorOutline to PhosphorIcons.Fill.WarningCircle,
        Icons.Rounded.EventBusy to PhosphorIcons.Fill.CalendarX,
        Icons.Rounded.ExpandLess to PhosphorIcons.Fill.CaretUp,
        Icons.Rounded.ExpandMore to PhosphorIcons.Fill.CaretDown,
        Icons.Rounded.Face to PhosphorIcons.Fill.Smiley,
        Icons.Rounded.FileUpload to PhosphorIcons.Fill.UploadSimple,
        Icons.Rounded.FitScreen to PhosphorIcons.Fill.ArrowsInSimple,
        Icons.Rounded.Flip to PhosphorIcons.Fill.FlipHorizontal,
        Icons.Rounded.Folder to PhosphorIcons.Fill.Folder,
        Icons.Rounded.FolderCopy to PhosphorIcons.Fill.Folders,
        Icons.Rounded.FolderOpen to PhosphorIcons.Fill.FolderOpen,
        Icons.Rounded.FolderSpecial to PhosphorIcons.Fill.FolderStar,
        Icons.Rounded.FontDownload to PhosphorIcons.Fill.Textbox,
        Icons.Rounded.FormatAlignCenter to PhosphorIcons.Fill.TextAlignCenter,
        Icons.Rounded.FormatBold to PhosphorIcons.Fill.TextB,
        Icons.Rounded.FormatItalic to PhosphorIcons.Fill.TextItalic,
        Icons.Rounded.FormatUnderlined to PhosphorIcons.Fill.TextUnderline,
        Icons.Rounded.Fullscreen to PhosphorIcons.Fill.ArrowsOut,
        Icons.Rounded.FullscreenExit to PhosphorIcons.Fill.ArrowsIn,
        Icons.Rounded.Gradient to PhosphorIcons.Fill.Gradient,
        Icons.Rounded.GridOn to PhosphorIcons.Fill.GridFour,
        Icons.Rounded.GridView to PhosphorIcons.Fill.GridFour,
        Icons.Rounded.Image to PhosphorIcons.Fill.Image,
        Icons.Rounded.ImageSearch to PhosphorIcons.Fill.MagnifyingGlass,
        Icons.Rounded.Info to PhosphorIcons.Fill.Info,
        Icons.Rounded.KeyboardArrowDown to PhosphorIcons.Fill.CaretDown,
        Icons.Rounded.Label to PhosphorIcons.Fill.Tag,
        Icons.Rounded.Language to PhosphorIcons.Fill.Globe,
        Icons.Rounded.Layers to PhosphorIcons.Fill.Stack,
        Icons.Rounded.LayersClear to PhosphorIcons.Fill.SelectionSlash,
        Icons.Rounded.LightMode to PhosphorIcons.Fill.Sun,
        Icons.Rounded.Lock to PhosphorIcons.Fill.Lock,
        Icons.Rounded.LockOpen to PhosphorIcons.Fill.LockOpen,
        Icons.Rounded.Menu to PhosphorIcons.Fill.List,
        Icons.Rounded.MoreHoriz to PhosphorIcons.Fill.DotsThree,
        Icons.Rounded.MoreVert to PhosphorIcons.Fill.DotsThreeVertical,
        Icons.Rounded.NoteAdd to PhosphorIcons.Fill.FilePlus,
        Icons.Rounded.Opacity to PhosphorIcons.Fill.DropHalf,
        Icons.Rounded.OpenInFull to PhosphorIcons.Fill.ArrowsOutSimple,
        Icons.Rounded.OpenWith to PhosphorIcons.Fill.ArrowsOutCardinal,
        Icons.Rounded.Palette to PhosphorIcons.Fill.Palette,
        Icons.Rounded.Pause to PhosphorIcons.Fill.Pause,
        Icons.Rounded.Payments to PhosphorIcons.Fill.CurrencyDollar,
        Icons.Rounded.Person to PhosphorIcons.Fill.User,
        Icons.Rounded.PhotoLibrary to PhosphorIcons.Fill.Images,
        Icons.Rounded.PictureInPictureAlt to PhosphorIcons.Fill.PictureInPicture,
        Icons.Rounded.PieChart to PhosphorIcons.Fill.ChartPie,
        Icons.Rounded.PlayArrow to PhosphorIcons.Fill.Play,
        Icons.Rounded.PlaylistAddCheck to PhosphorIcons.Fill.ListChecks,
        Icons.Rounded.Public to PhosphorIcons.Fill.Globe,
        Icons.Rounded.Refresh to PhosphorIcons.Fill.ArrowsClockwise,
        Icons.Rounded.Remove to PhosphorIcons.Fill.Minus,
        Icons.Rounded.RestartAlt to PhosphorIcons.Fill.ArrowCounterClockwise,
        Icons.Rounded.Restore to PhosphorIcons.Fill.ClockCounterClockwise,
        Icons.Rounded.RestoreFromTrash to PhosphorIcons.Fill.ArrowArcLeft,
        Icons.Rounded.Rotate90DegreesCw to PhosphorIcons.Fill.ArrowClockwise,
        Icons.Rounded.RotateRight to PhosphorIcons.Fill.ArrowClockwise,
        Icons.Rounded.Save to PhosphorIcons.Fill.FloppyDisk,
        Icons.Rounded.Schedule to PhosphorIcons.Fill.Clock,
        Icons.Rounded.Search to PhosphorIcons.Fill.MagnifyingGlass,
        Icons.Rounded.SelectAll to PhosphorIcons.Fill.SelectionAll,
        Icons.Rounded.Sell to PhosphorIcons.Fill.Tag,
        Icons.Rounded.SentimentSatisfied to PhosphorIcons.Fill.Smiley,
        Icons.Rounded.Settings to PhosphorIcons.Fill.Gear,
        Icons.Rounded.Shuffle to PhosphorIcons.Fill.Shuffle,
        Icons.Rounded.SkipNext to PhosphorIcons.Fill.SkipForward,
        Icons.Rounded.SkipPrevious to PhosphorIcons.Fill.SkipBack,
        Icons.Rounded.Slideshow to PhosphorIcons.Fill.MonitorPlay,
        Icons.Rounded.SmartDisplay to PhosphorIcons.Fill.YoutubeLogo,
        Icons.Rounded.Speed to PhosphorIcons.Fill.Speedometer,
        Icons.Rounded.Star to PhosphorIcons.Fill.Star,
        Icons.Rounded.Stop to PhosphorIcons.Fill.Stop,
        Icons.Rounded.Style to PhosphorIcons.Fill.Swatches,
        Icons.Rounded.SwapHoriz to PhosphorIcons.Fill.ArrowsHorizontal,
        Icons.Rounded.SwapVert to PhosphorIcons.Fill.ArrowsVertical,
        Icons.Rounded.SystemUpdate to PhosphorIcons.Fill.DownloadSimple,
        Icons.Rounded.TextFields to PhosphorIcons.Fill.TextAa,
        Icons.Rounded.Timer to PhosphorIcons.Fill.Timer,
        Icons.Rounded.TimerOff to PhosphorIcons.Fill.Hourglass,
        Icons.Rounded.Tune to PhosphorIcons.Fill.SlidersHorizontal,
        Icons.Rounded.UnfoldLess to PhosphorIcons.Fill.ArrowsIn,
        Icons.Rounded.UnfoldMore to PhosphorIcons.Fill.ArrowsOut,
        Icons.Rounded.VerticalAlignTop to PhosphorIcons.Fill.AlignTop,
        Icons.Rounded.ViewAgenda to PhosphorIcons.Fill.Rows,
        Icons.Rounded.ViewCarousel to PhosphorIcons.Fill.Cards,
        Icons.Rounded.ViewInAr to PhosphorIcons.Fill.Cube,
        Icons.Rounded.Visibility to PhosphorIcons.Fill.Eye,
        Icons.Rounded.VisibilityOff to PhosphorIcons.Fill.EyeSlash,
        Icons.Rounded.VolumeUp to PhosphorIcons.Fill.SpeakerHigh,
        Icons.Rounded.WarningAmber to PhosphorIcons.Fill.Warning,
        Icons.Rounded.Workspaces to PhosphorIcons.Fill.SelectionBackground,
        Icons.Rounded.ZoomIn to PhosphorIcons.Fill.MagnifyingGlassPlus,
        Icons.Rounded.ZoomOutMap to PhosphorIcons.Fill.ArrowsOut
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
        StudioTab.REFERENCES -> if (selected) PhosphorIcons.Fill.Images else PhosphorIcons.Regular.RegularImages
        StudioTab.BOARD -> if (selected) PhosphorIcons.Fill.SquaresFour else PhosphorIcons.Regular.RegularSquaresFour
        StudioTab.TEXTO -> if (selected) PhosphorIcons.Fill.TextAa else PhosphorIcons.Regular.RegularTextAa
        StudioTab.CHARACTERS -> if (selected) PhosphorIcons.Fill.Smiley else PhosphorIcons.Regular.RegularSmiley
        StudioTab.COLOR -> if (selected) PhosphorIcons.Fill.Palette else PhosphorIcons.Regular.RegularPalette
        StudioTab.SKETCHBOOK -> if (selected) PhosphorIcons.Fill.BookOpen else PhosphorIcons.Regular.RegularBookOpen
        StudioTab.ORGANIZER -> if (selected) PhosphorIcons.Fill.FolderOpen else PhosphorIcons.Regular.RegularFolderOpen
        StudioTab.COMMISSIONS -> if (selected) PhosphorIcons.Fill.Kanban else PhosphorIcons.Regular.RegularKanban
        StudioTab.ROULETTE -> if (selected) PhosphorIcons.Fill.ChartPie else PhosphorIcons.Regular.RegularChartPie
        StudioTab.SETTINGS -> if (selected) PhosphorIcons.Fill.Gear else PhosphorIcons.Regular.RegularGear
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
