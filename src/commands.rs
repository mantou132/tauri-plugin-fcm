use tauri::{AppHandle, Manager, Runtime};

use crate::mobile as platform;
use crate::models::{
    CreateChannelArgs, FcmToken, OpenedNotification, PermissionStatus, SendNotificationArgs,
    SetForegroundFilterArgs,
};

#[tauri::command]
pub async fn get_token<R: Runtime>(app: AppHandle<R>) -> crate::Result<FcmToken> {
    app.state::<platform::Fcm<R>>().inner().get_token()
}

#[tauri::command]
pub async fn request_permissions<R: Runtime>(app: AppHandle<R>) -> crate::Result<PermissionStatus> {
    app.state::<platform::Fcm<R>>()
        .inner()
        .request_permissions()
}

#[tauri::command]
pub async fn check_permissions<R: Runtime>(app: AppHandle<R>) -> crate::Result<PermissionStatus> {
    app.state::<platform::Fcm<R>>().inner().check_permissions()
}

#[tauri::command]
pub async fn register<R: Runtime>(app: AppHandle<R>) -> crate::Result<()> {
    app.state::<platform::Fcm<R>>().inner().register()
}

#[tauri::command]
pub async fn delete_token<R: Runtime>(app: AppHandle<R>) -> crate::Result<()> {
    app.state::<platform::Fcm<R>>().inner().delete_token()
}

#[tauri::command]
pub async fn create_channel<R: Runtime>(
    app: AppHandle<R>,
    args: CreateChannelArgs,
) -> crate::Result<()> {
    app.state::<platform::Fcm<R>>().inner().create_channel(args)
}

#[tauri::command]
pub async fn send_notification<R: Runtime>(
    app: AppHandle<R>,
    args: SendNotificationArgs,
) -> crate::Result<()> {
    app.state::<platform::Fcm<R>>()
        .inner()
        .send_notification(args)
}

#[tauri::command]
pub async fn take_opened_notification<R: Runtime>(
    app: AppHandle<R>,
) -> crate::Result<OpenedNotification> {
    app.state::<platform::Fcm<R>>()
        .inner()
        .take_opened_notification()
}

#[tauri::command]
pub async fn set_foreground_filter<R: Runtime>(
    app: AppHandle<R>,
    args: SetForegroundFilterArgs,
) -> crate::Result<()> {
    app.state::<platform::Fcm<R>>()
        .inner()
        .set_foreground_filter(args.filter)
}
